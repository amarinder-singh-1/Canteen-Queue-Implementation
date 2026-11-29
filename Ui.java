import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/**
 * The custom-painted component kit used by every screen: cards, buttons, fields, chips,
 * dialogs, toasts, tables... They all read their colours from Theme while painting,
 * which is what makes dark / light mode a one-line switch.
 */
public final class Ui {

    public static final int SH = 9; // room reserved around a Card for its soft shadow

    private Ui() { }

    // =====================================================================
    //  Small helpers
    // =====================================================================

    public static void hq(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    /** Transparent panel (the default JPanel paints a grey background). */
    public static JPanel panel(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    public static Cursor hand() {
        return Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
    }

    public static Component gap(int w, int h) {
        return Box.createRigidArea(new Dimension(w, h));
    }

    /** Calls cb(true/false) when the mouse enters / leaves root (children included). */
    public static void hoverTree(JComponent root, Consumer<Boolean> cb) {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { cb.accept(true); }
            @Override public void mouseExited(MouseEvent e) { cb.accept(root.getMousePosition(true) != null); }
        };
        addMouse(root, ma);
    }

    private static void addMouse(Component c, MouseAdapter ma) {
        c.addMouseListener(ma);
        if (c instanceof Container) {
            for (Component k : ((Container) c).getComponents()) addMouse(k, ma);
        }
    }

    // =====================================================================
    //  Label
    // =====================================================================

    public static class Label extends JLabel {
        public enum Style { H1, H2, H3, BODY, BOLD, MUTED, SMALL, CAPTION, ACCENT }

        private final Style style;
        private Color fixed;

        public Label(String text, Style style) {
            super(text);
            this.style = style;
            setOpaque(false);
            switch (style) {
                case H1:      setFont(Theme.font(Font.BOLD, 30f)); break;
                case H2:      setFont(Theme.font(Font.BOLD, 22f)); break;
                case H3:      setFont(Theme.font(Font.BOLD, 16f)); break;
                case BOLD:    setFont(Theme.font(Font.BOLD, 14f)); break;
                case SMALL:   setFont(Theme.font(Font.PLAIN, 12f)); break;
                case CAPTION: setFont(Theme.font(Font.BOLD, 11f)); break;
                case ACCENT:  setFont(Theme.font(Font.BOLD, 14f)); break;
                default:      setFont(Theme.font(Font.PLAIN, 14f)); break;
            }
        }

        public Label color(Color c) { fixed = c; return this; }

        public Label size(float s, boolean bold) {
            setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, s));
            return this;
        }

        @Override public Color getForeground() {
            if (fixed != null) return fixed;
            if (style == null) return Theme.text(); // called by JLabel's constructor before the field is set
            switch (style) {
                case MUTED: case SMALL: case CAPTION: return Theme.muted();
                case ACCENT: return Theme.accentA();
                default: return Theme.text();
            }
        }
    }

    // =====================================================================
    //  Card - rounded surface with a soft shadow
    // =====================================================================

    public static class Card extends JPanel {
        private final int arc;
        private float glow;
        private Color fill;
        private boolean alt;
        private boolean shadow = true;

        public Card(int arc, int innerPad) {
            this.arc = arc;
            setOpaque(false);
            setBorder(new EmptyBorder(SH + innerPad, SH + innerPad, SH + innerPad, SH + innerPad));
        }

        public Card fill(Color c) { fill = c; return this; }
        public Card alt() { alt = true; return this; }
        public Card noShadow() { shadow = false; return this; }
        public void setGlow(float g) { if (g != glow) { glow = g; repaint(); } }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            float x = SH, y = SH - 2, cw = getWidth() - 2 * SH, ch = getHeight() - 2 * SH;
            if (cw <= 0 || ch <= 0) { g.dispose(); return; }
            if (shadow) {
                int base = Theme.isDark() ? 20 : 11;
                for (int i = SH; i >= 1; i--) {
                    float f = (float) (SH - i + 1) / SH;
                    g.setColor(new Color(0, 0, 0, Math.min(255, (int) (base * f * (1 + glow * .7f)))));
                    g.fill(new RoundRectangle2D.Float(x - i, y - i + 4, cw + 2 * i, ch + 2 * i, arc + 2 * i, arc + 2 * i));
                }
            }
            RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, cw, ch, arc, arc);
            if (alt) {
                g.setColor(Theme.surface2());
            } else if (fill != null) {
                g.setColor(fill);
            } else {
                g.setPaint(new GradientPaint(0, y, Theme.mix(Theme.surface(), Color.WHITE, Theme.isDark() ? .035f : 0f),
                        0, y + ch, Theme.surface()));
            }
            g.fill(shape);
            g.setColor(Theme.border());
            g.draw(new RoundRectangle2D.Float(x + .5f, y + .5f, cw - 1, ch - 1, arc, arc));
            if (glow > 0.01f) {
                g.setPaint(new GradientPaint(x, y, Theme.alpha(Theme.accentA(), (int) (230 * glow)),
                        x + cw, y + ch, Theme.alpha(Theme.accentB(), (int) (230 * glow))));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new RoundRectangle2D.Float(x + .8f, y + .8f, cw - 1.6f, ch - 1.6f, arc, arc));
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Hoverable base (buttons, chips, nav items)
    // =====================================================================

    public abstract static class Hoverable extends JComponent {
        protected float hover;
        protected boolean pressed;
        private float target;
        private final Timer timer;
        private Runnable action;

        protected Hoverable() {
            setCursor(hand());
            setFocusable(false);
            timer = new Timer(15, e -> {
                hover += (target - hover) * .35f;
                if (Math.abs(target - hover) < .02f) { hover = target; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { target = 1; timer.start(); }
                @Override public void mouseExited(MouseEvent e) { target = 0; pressed = false; timer.start(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    boolean fire = pressed && contains(e.getPoint());
                    pressed = false;
                    repaint();
                    if (fire && isEnabled() && action != null) action.run();
                }
            });
        }

        public void onClick(Runnable r) { action = r; }
    }

    // =====================================================================
    //  Button
    // =====================================================================

    public static class Button extends Hoverable {
        public enum Kind { PRIMARY, SECONDARY, GHOST, DANGER, SUCCESS }

        private String text;
        private Icons.Kind icon;
        private Kind kind;
        private int radius = -1;

        public Button(String text, Icons.Kind icon, Kind kind, Runnable action) {
            this.text = text;
            this.icon = icon;
            this.kind = kind;
            onClick(action);
            setFont(Theme.font(Font.BOLD, 13.5f));
            if (text == null) setPreferredSize(new Dimension(36, 36));
            else setPreferredSize(new Dimension(textWidth() + (icon != null ? 26 : 0) + 44, 40));
        }

        private int textWidth() {
            return text == null ? 0 : getFontMetrics(getFont()).stringWidth(text);
        }

        public Button size(int w, int h) { setPreferredSize(new Dimension(w, h)); return this; }
        public Button radius(int r) { radius = r; return this; }
        public void setText(String t) { text = t; repaint(); }
        public void setKind(Kind k) { kind = k; repaint(); }
        public void setIcon(Icons.Kind i) { icon = i; repaint(); }

        @Override public void setEnabled(boolean b) { super.setEnabled(b); setCursor(b ? hand() : Cursor.getDefaultCursor()); repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            int w = getWidth(), h = getHeight();
            if (!isEnabled()) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, .42f));
            float hv = isEnabled() ? hover : 0;
            int arc = radius >= 0 ? radius : h;
            int oy = pressed && isEnabled() ? 1 : 0;
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, oy, w - 1, h - 1, arc, arc);
            Color fg;
            switch (kind) {
                case PRIMARY:
                    g.setPaint(new GradientPaint(0, 0, Theme.mix(Theme.accentA(), Color.WHITE, hv * .16f),
                            w, h, Theme.mix(Theme.accentB(), Color.WHITE, hv * .16f)));
                    g.fill(shape);
                    fg = Color.WHITE;
                    break;
                case SUCCESS:
                    g.setPaint(new GradientPaint(0, 0, Theme.mix(Theme.success(), Color.WHITE, hv * .16f),
                            w, h, Theme.mix(Theme.success(), Color.BLACK, .22f)));
                    g.fill(shape);
                    fg = Color.WHITE;
                    break;
                case DANGER:
                    g.setColor(Theme.alpha(Theme.danger(), (int) (20 + hv * 60)));
                    g.fill(shape);
                    g.setColor(Theme.alpha(Theme.danger(), 120));
                    g.draw(shape);
                    fg = Theme.danger();
                    break;
                case GHOST:
                    g.setColor(Theme.alpha(Theme.text(), (int) (hv * 22)));
                    g.fill(shape);
                    fg = Theme.mix(Theme.muted(), Theme.text(), hv);
                    break;
                default:
                    g.setColor(Theme.mix(Theme.surface2(), Theme.text(), hv * .08f));
                    g.fill(shape);
                    g.setColor(Theme.border());
                    g.draw(shape);
                    fg = Theme.text();
                    break;
            }
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int iconSize = text == null ? 18 : 16;
            int tw = text == null ? 0 : fm.stringWidth(text);
            int total = (icon != null ? iconSize : 0) + (icon != null && text != null ? 8 : 0) + tw;
            int x = (w - total) / 2;
            if (icon != null) {
                Icons.paint(g, icon, x, (h - iconSize) / 2.0 + oy, iconSize, fg);
                x += iconSize + 8;
            }
            if (text != null) {
                g.setColor(fg);
                g.drawString(text, x, (h + fm.getAscent() - fm.getDescent()) / 2 + oy);
            }
            g.dispose();
        }
    }

    // =====================================================================
    //  Chip (category filter pill)
    // =====================================================================

    public static class Chip extends Hoverable {
        private final String text;
        private boolean selected;

        public Chip(String text, Runnable action) {
            this.text = text;
            setFont(Theme.font(Font.BOLD, 13f));
            onClick(action);
            setPreferredSize(new Dimension(getFontMetrics(getFont()).stringWidth(text) + 34, 36));
        }

        public void setSelected(boolean s) { selected = s; repaint(); }
        public boolean isSelected() { return selected; }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, h, h);
            Color fg;
            if (selected) {
                g.setPaint(new GradientPaint(0, 0, Theme.accentA(), w, h, Theme.accentB()));
                g.fill(shape);
                fg = Color.WHITE;
            } else {
                g.setColor(Theme.mix(Theme.surface2(), Theme.text(), hover * .07f));
                g.fill(shape);
                g.setColor(Theme.border());
                g.draw(shape);
                fg = Theme.mix(Theme.muted(), Theme.text(), hover);
            }
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(fg);
            g.drawString(text, (w - fm.stringWidth(text)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    // =====================================================================
    //  Sidebar navigation item
    // =====================================================================

    public static class NavItem extends Hoverable {
        private final String text;
        private final Icons.Kind icon;
        private boolean selected;

        public NavItem(String text, Icons.Kind icon, Runnable action) {
            this.text = text;
            this.icon = icon;
            setFont(Theme.font(Font.BOLD, 14f));
            onClick(action);
            setPreferredSize(new Dimension(200, 46));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        }

        public void setSelected(boolean s) { selected = s; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 2, w - 1, h - 5, 16, 16);
            Color fg;
            if (selected) {
                g.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.accentA(), 52), w, 0, Theme.alpha(Theme.accentB(), 24)));
                g.fill(shape);
                g.setPaint(new GradientPaint(0, 0, Theme.accentA(), 0, h, Theme.accentB()));
                g.fill(new RoundRectangle2D.Float(0, 11, 4, h - 22, 4, 4));
                fg = Theme.text();
            } else {
                g.setColor(Theme.alpha(Theme.text(), (int) (hover * 14)));
                g.fill(shape);
                fg = Theme.mix(Theme.muted(), Theme.text(), hover);
            }
            Icons.paint(g, icon, 18, (h - 20) / 2.0, 20, selected ? Theme.accentA() : fg);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(fg);
            g.drawString(text, 50, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    // =====================================================================
    //  Badge (small coloured pill)
    // =====================================================================

    public static class Badge extends JComponent {
        private String text;
        private Color color;
        private Icons.Kind icon;

        public Badge(String text, Color color) {
            this.text = text;
            this.color = color;
            setFont(Theme.font(Font.BOLD, 11.5f));
        }

        public Badge icon(Icons.Kind k) { icon = k; return this; }
        public void set(String t, Color c) { text = t; color = c; revalidate(); repaint(); }

        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(text) + 24 + (icon != null ? 16 : 0), 26);
        }

        @Override public Dimension getMaximumSize() { return getPreferredSize(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            Color c = color != null ? color : Theme.accentA();
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, h, h);
            g.setColor(Theme.alpha(c, 34));
            g.fill(shape);
            g.setColor(Theme.alpha(c, 110));
            g.draw(shape);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int x = 12;
            if (icon != null) { Icons.paint(g, icon, x - 2, (h - 13) / 2.0, 13, c); x += 16; }
            g.setColor(c);
            g.drawString(text, x, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    // =====================================================================
    //  Text fields
    // =====================================================================

    private static void paintFieldBg(Graphics2D g, JComponent c, boolean focus, Icons.Kind icon) {
        int w = c.getWidth(), h = c.getHeight();
        RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 16, 16);
        g.setColor(Theme.surface2());
        g.fill(shape);
        if (focus) {
            g.setPaint(new GradientPaint(0, 0, Theme.accentA(), w, h, Theme.accentB()));
            g.setStroke(new BasicStroke(1.8f));
        } else {
            g.setColor(Theme.border());
        }
        g.draw(shape);
        if (icon != null) Icons.paint(g, icon, 14, (h - 18) / 2.0, 18, focus ? Theme.accentA() : Theme.muted());
    }

    private static void paintPlaceholder(Graphics2D g, JComponent c, String ph, Insets in) {
        g.setFont(c.getFont());
        g.setColor(Theme.faint());
        FontMetrics fm = g.getFontMetrics();
        g.drawString(ph, in.left, (c.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
    }

    public static class Field extends JTextField {
        private final String placeholder;
        private final Icons.Kind icon;

        public Field(String placeholder, Icons.Kind icon) {
            this.placeholder = placeholder;
            this.icon = icon;
            setOpaque(false);
            setFont(Theme.font(Font.PLAIN, 14f));
            setBorder(new EmptyBorder(11, icon != null ? 44 : 16, 11, 16));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        @Override public Color getForeground() { return Theme.text(); }
        @Override public Color getCaretColor() { return Theme.accentA(); }
        @Override public Color getSelectionColor() { return Theme.alpha(Theme.accentA(), 110); }
        @Override public Color getSelectedTextColor() { return Theme.text(); }
        @Override public Dimension getPreferredSize() { Dimension d = super.getPreferredSize(); return new Dimension(d.width, 46); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            paintFieldBg(g, this, isFocusOwner(), icon);
            g.dispose();
            super.paintComponent(g0);
            if (getText().isEmpty() && placeholder != null) {
                Graphics2D g2 = (Graphics2D) g0.create();
                hq(g2);
                paintPlaceholder(g2, this, placeholder, getInsets());
                g2.dispose();
            }
        }
    }

    public static class PassField extends JPasswordField {
        private final String placeholder;

        public PassField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(Theme.font(Font.PLAIN, 14f));
            setBorder(new EmptyBorder(11, 44, 11, 16));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        @Override public Color getForeground() { return Theme.text(); }
        @Override public Color getCaretColor() { return Theme.accentA(); }
        @Override public Color getSelectionColor() { return Theme.alpha(Theme.accentA(), 110); }
        @Override public Color getSelectedTextColor() { return Theme.text(); }
        @Override public Dimension getPreferredSize() { Dimension d = super.getPreferredSize(); return new Dimension(d.width, 46); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            paintFieldBg(g, this, isFocusOwner(), Icons.Kind.LOCK);
            g.dispose();
            super.paintComponent(g0);
            if (getPassword().length == 0 && placeholder != null) {
                Graphics2D g2 = (Graphics2D) g0.create();
                hq(g2);
                paintPlaceholder(g2, this, placeholder, getInsets());
                g2.dispose();
            }
        }
    }

    /** Read-only multi-line text that follows the theme (used for the receipt text and the activity log). */
    public static class TextArea extends JTextArea {
        public TextArea() {
            setOpaque(false);
            setEditable(false);
            setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            setBorder(new EmptyBorder(10, 12, 10, 12));
        }
        @Override public Color getForeground() { return Theme.text(); }
        @Override public Color getCaretColor() { return Theme.accentA(); }
        @Override public Color getSelectionColor() { return Theme.alpha(Theme.accentA(), 110); }
        @Override public Color getSelectedTextColor() { return Theme.text(); }
    }

    // =====================================================================
    //  Scroll pane with a slim scrollbar
    // =====================================================================

    public static class Scroll extends JScrollPane {
        public Scroll(Component view) {
            super(view);
            setBorder(null);
            setOpaque(false);
            getViewport().setOpaque(false);
            setViewportBorder(null);
            getVerticalScrollBar().setUI(new SlimBar());
            getHorizontalScrollBar().setUI(new SlimBar());
            getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
            getVerticalScrollBar().setUnitIncrement(22);
            getVerticalScrollBar().setOpaque(false);
            getHorizontalScrollBar().setOpaque(false);
            setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
        }
    }

    private static class SlimBar extends BasicScrollBarUI {
        private static JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            g.setColor(Theme.alpha(Theme.muted(), isThumbRollover() ? 150 : 90));
            g.fill(new RoundRectangle2D.Float(r.x + 3, r.y + 2, r.width - 6, r.height - 4, r.width - 6, r.width - 6));
            g.dispose();
        }
    }

    // =====================================================================
    //  Wrapping grid inside a scroll pane
    // =====================================================================

    public static class WrapGrid implements LayoutManager {
        private final int minW, cellH, gap;

        public WrapGrid(int minW, int cellH, int gap) {
            this.minW = minW;
            this.cellH = cellH;
            this.gap = gap;
        }

        private int cols(int width) { return Math.max(1, (width + gap) / (minW + gap)); }

        public int heightFor(Container p, int width) {
            int n = p.getComponentCount();
            int rows = (n + cols(width) - 1) / cols(width);
            return rows == 0 ? 0 : rows * cellH + (rows - 1) * gap;
        }

        @Override public void addLayoutComponent(String name, Component comp) { }
        @Override public void removeLayoutComponent(Component comp) { }
        @Override public Dimension preferredLayoutSize(Container p) { return new Dimension(minW, heightFor(p, Math.max(minW, p.getWidth()))); }
        @Override public Dimension minimumLayoutSize(Container p) { return new Dimension(minW, cellH); }

        @Override public void layoutContainer(Container p) {
            int width = p.getWidth();
            int cols = cols(width);
            int cw = (width - (cols - 1) * gap) / cols;
            for (int i = 0; i < p.getComponentCount(); i++) {
                int r = i / cols, c = i % cols;
                p.getComponent(i).setBounds(c * (cw + gap), r * (cellH + gap), cw, cellH);
            }
        }
    }

    public static class ScrollPanel extends JPanel implements Scrollable {
        public ScrollPanel(LayoutManager lm) {
            super(lm);
            setOpaque(false);
        }

        @Override public Dimension getPreferredSize() {
            LayoutManager lm = getLayout();
            if (lm instanceof WrapGrid) {
                Container par = getParent();
                int w = par instanceof JViewport ? par.getWidth() : Math.max(getWidth(), 300);
                return new Dimension(w, ((WrapGrid) lm).heightFor(this, w));
            }
            return super.getPreferredSize();
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 28; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(60, r.height - 60); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    // =====================================================================
    //  Stepper  [-] 3 [+]
    // =====================================================================

    public static class Stepper extends JPanel {
        private int value, min, max;
        private final Label lbl;
        private Runnable onChange;

        public Stepper(int value, int min, int max) {
            super(new FlowLayout(FlowLayout.CENTER, 6, 0));
            setOpaque(false);
            this.value = value;
            this.min = min;
            this.max = max;
            lbl = new Label(String.valueOf(value), Label.Style.BOLD);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setPreferredSize(new Dimension(34, 30));
            add(new Button(null, Icons.Kind.MINUS, Button.Kind.SECONDARY, () -> setValue(this.value - 1)).size(30, 30));
            add(lbl);
            add(new Button(null, Icons.Kind.PLUS, Button.Kind.SECONDARY, () -> setValue(this.value + 1)).size(30, 30));
        }

        public int getValue() { return value; }

        public void setValue(int v) {
            v = Math.max(min, Math.min(max, v));
            if (v == value) return;
            value = v;
            lbl.setText(String.valueOf(v));
            if (onChange != null) onChange.run();
        }

        public void onChange(Runnable r) { onChange = r; }
    }

    // =====================================================================
    //  Theme switch (sun / moon)
    // =====================================================================

    public static class ThemeSwitch extends JComponent {
        private float pos = Theme.isDark() ? 1f : 0f;
        private Timer timer;

        public ThemeSwitch() {
            setPreferredSize(new Dimension(66, 34));
            setMaximumSize(new Dimension(66, 34));
            setCursor(hand());
            setToolTipText("Switch dark / light mode");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { Theme.toggle(); }
            });
            Theme.addListener(this::animate);
        }

        private void animate() {
            if (timer != null) timer.stop();
            timer = new Timer(14, e -> {
                float t = Theme.isDark() ? 1f : 0f;
                pos += Math.signum(t - pos) * .1f;
                if (Math.abs(t - pos) < .1f) { pos = t; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            timer.start();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            int w = getWidth(), h = getHeight();
            Color a = Theme.mix(new Color(0xFFD27A), new Color(0x2B3252), pos);
            Color b = Theme.mix(new Color(0xFF9A4D), new Color(0x161A2E), pos);
            g.setPaint(new GradientPaint(0, 0, a, w, h, b));
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, h, h));
            g.setColor(Theme.alpha(Color.WHITE, 50));
            g.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, h, h));
            int k = h - 8;
            float x = 4 + pos * (w - h);
            g.setColor(new Color(0, 0, 0, 40));
            g.fill(new Ellipse2D.Float(x, 5, k, k));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Float(x, 4, k, k));
            Icons.paint(g, pos > .5f ? Icons.Kind.MOON : Icons.Kind.SUN, x + 5, 9, k - 10, pos > .5f ? new Color(0x4B52C9) : new Color(0xF08A1C));
            g.dispose();
        }
    }

    // =====================================================================
    //  Backdrop - screen background with soft colour glows
    // =====================================================================

    public static class Backdrop extends JPanel {
        protected float phase;
        private Timer timer;

        public Backdrop(LayoutManager lm) {
            super(lm);
            setOpaque(true);
        }

        public void animate(boolean on) {
            if (on && timer == null) {
                timer = new Timer(33, e -> { phase += .006f; repaint(); });
                timer.start();
            } else if (!on && timer != null) {
                timer.stop();
                timer = null;
            }
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Theme.bg());
            g.fillRect(0, 0, w, h);
            float r = Math.max(w, h) * .62f;
            int a = Theme.isDark() ? 62 : 52;
            glow(g, w * (.08f + .05f * (float) Math.sin(phase)), h * (.02f + .04f * (float) Math.cos(phase * .8f)), r, Theme.alpha(Theme.accentA(), a));
            glow(g, w * (.95f + .04f * (float) Math.cos(phase * .9f)), h * (.98f - .05f * (float) Math.sin(phase)), r, Theme.alpha(Theme.accentB(), a));
            g.dispose();
        }

        private static void glow(Graphics2D g, float cx, float cy, float r, Color c) {
            g.setPaint(new RadialGradientPaint(cx, cy, r, new float[]{0f, 1f}, new Color[]{c, Theme.alpha(c, 0)}));
            g.fill(new java.awt.geom.Rectangle2D.Float(cx - r, cy - r, 2 * r, 2 * r));
        }
    }

    // =====================================================================
    //  Modal dialogs
    // =====================================================================

    public enum Tone { INFO, SUCCESS, WARN, ERROR }

    public static Color toneColor(Tone t) {
        switch (t) {
            case SUCCESS: return Theme.success();
            case WARN: return Theme.warn();
            case ERROR: return Theme.danger();
            default: return Theme.info();
        }
    }

    private static Icons.Kind toneIcon(Tone t) {
        switch (t) {
            case SUCCESS: return Icons.Kind.CHECK;
            case WARN: return Icons.Kind.CLOCK;
            case ERROR: return Icons.Kind.CLOSE;
            default: return Icons.Kind.RECEIPT;
        }
    }

    private static class IconDisc extends JComponent {
        private final Tone tone;
        IconDisc(Tone tone) { this.tone = tone; setPreferredSize(new Dimension(52, 52)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            Color c = toneColor(tone);
            g.setColor(Theme.alpha(c, 36));
            g.fill(new Ellipse2D.Float(0, 0, 51, 51));
            Icons.paint(g, toneIcon(tone), 13, 13, 26, c);
            g.dispose();
        }
    }

    public static class Modal {
        private final JDialog dialog;

        public Modal(Component parent, JComponent body, int width) {
            Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
            dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setUndecorated(true);
            try {
                dialog.setBackground(new Color(0, 0, 0, 0));
            } catch (Exception ignored) {
                // translucent windows not supported: the corners just stay square
            }
            Card card = new Card(26, 26);
            card.setLayout(new BorderLayout());
            body.setPreferredSize(new Dimension(width, body.getPreferredSize().height));
            card.add(body, BorderLayout.CENTER);
            JPanel root = panel(new BorderLayout());
            root.add(card, BorderLayout.CENTER);
            dialog.setContentPane(root);
            dialog.getRootPane().setOpaque(false);
            dialog.getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }

        public void show() {
            dialog.pack();
            dialog.setLocationRelativeTo(dialog.getOwner());
            dialog.setVisible(true);
        }

        public void close() { dialog.dispose(); }
    }

    private static String htmlText(String text, int width) {
        String esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        return "<html><body style='width:" + width + "px'>" + esc + "</body></html>";
    }

    public static void notice(Component parent, Tone tone, String title, String text) {
        JPanel body = panel(new BorderLayout(18, 0));
        body.add(new IconDisc(tone), BorderLayout.WEST);
        JPanel mid = panel(new BorderLayout(0, 8));
        mid.add(new Label(title, Label.Style.H3), BorderLayout.NORTH);
        Label msg = new Label(htmlText(text, 300), Label.Style.MUTED);
        mid.add(msg, BorderLayout.CENTER);
        body.add(mid, BorderLayout.CENTER);
        JPanel btns = panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        Modal[] m = new Modal[1];
        btns.setBorder(new EmptyBorder(22, 0, 0, 0));
        btns.add(new Button("Got it", null, Button.Kind.PRIMARY, () -> m[0].close()).size(110, 40));
        JPanel wrap = panel(new BorderLayout());
        wrap.add(body, BorderLayout.CENTER);
        wrap.add(btns, BorderLayout.SOUTH);
        m[0] = new Modal(parent, wrap, 440);
        m[0].show();
    }

    public static boolean confirm(Component parent, String title, String text, String okText, boolean danger) {
        JPanel body = panel(new BorderLayout(18, 0));
        body.add(new IconDisc(danger ? Tone.WARN : Tone.INFO), BorderLayout.WEST);
        JPanel mid = panel(new BorderLayout(0, 8));
        mid.add(new Label(title, Label.Style.H3), BorderLayout.NORTH);
        mid.add(new Label(htmlText(text, 320), Label.Style.MUTED), BorderLayout.CENTER);
        body.add(mid, BorderLayout.CENTER);
        boolean[] result = {false};
        Modal[] m = new Modal[1];
        JPanel btns = panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setBorder(new EmptyBorder(22, 0, 0, 0));
        btns.add(new Button("Cancel", null, Button.Kind.SECONDARY, () -> m[0].close()).size(100, 40));
        btns.add(new Button(okText, null, danger ? Button.Kind.DANGER : Button.Kind.PRIMARY, () -> { result[0] = true; m[0].close(); })
                .size(Math.max(120, okText.length() * 9 + 40), 40));
        JPanel wrap = panel(new BorderLayout());
        wrap.add(body, BorderLayout.CENTER);
        wrap.add(btns, BorderLayout.SOUTH);
        m[0] = new Modal(parent, wrap, 470);
        m[0].show();
        return result[0];
    }

    // =====================================================================
    //  Toast (small message that fades away)
    // =====================================================================

    public static class Toast extends JComponent {
        private String msg = "";
        private Tone tone = Tone.INFO;
        private float alpha;
        private long start;
        private Timer timer;

        public Toast() {
            setOpaque(false);
            setFont(Theme.font(Font.BOLD, 14f));
        }

        @Override public boolean contains(int x, int y) { return false; } // never blocks clicks

        public void show(String message, Tone t) {
            msg = message;
            tone = t;
            start = System.currentTimeMillis();
            if (timer != null) timer.stop();
            timer = new Timer(25, e -> {
                long el = System.currentTimeMillis() - start;
                if (el < 220) alpha = el / 220f;
                else if (el < 2600) alpha = 1f;
                else if (el < 2950) alpha = 1f - (el - 2600) / 350f;
                else { alpha = 0; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            timer.start();
        }

        @Override protected void paintComponent(Graphics g0) {
            if (alpha <= 0.01f) return;
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(msg) + 78, h = 50;
            int x = (getWidth() - w) / 2;
            int y = getHeight() - 92 + (int) ((1 - alpha) * 16);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
            for (int i = 8; i >= 1; i--) {
                g.setColor(new Color(0, 0, 0, 10));
                g.fill(new RoundRectangle2D.Float(x - i, y - i + 5, w + 2 * i, h + 2 * i, h + 2 * i, h + 2 * i));
            }
            g.setColor(Theme.isDark() ? Theme.mix(Theme.surface2(), Color.WHITE, .06f) : Theme.surface());
            g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
            g.setColor(Theme.border());
            g.draw(new RoundRectangle2D.Float(x + .5f, y + .5f, w - 1, h - 1, h, h));
            Color c = toneColor(tone);
            g.setColor(Theme.alpha(c, 40));
            g.fill(new Ellipse2D.Float(x + 9, y + 9, 32, 32));
            Icons.paint(g, toneIcon(tone), x + 15, y + 15, 20, c);
            g.setColor(Theme.text());
            g.drawString(msg, x + 54, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    // =====================================================================
    //  Tables
    // =====================================================================

    private static class CellRenderer extends JLabel implements TableCellRenderer {
        private final int statusCol, boldCol;
        private boolean selected;
        private int row;
        private boolean pill;
        private Color pillColor = Color.GRAY;

        CellRenderer(int statusCol, int boldCol) {
            this.statusCol = statusCol;
            this.boldCol = boldCol;
            setOpaque(false);
            setBorder(new EmptyBorder(0, 14, 0, 14));
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            String s = v == null ? "" : v.toString();
            setText(s);
            selected = sel;
            row = r;
            pill = c == statusCol;
            boolean bold = c == boldCol;
            setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, 13.5f));
            if (pill) {
                try { pillColor = Theme.statusColor(OrderStatus.valueOf(s)); } catch (IllegalArgumentException e) { pillColor = Theme.muted(); }
            }
            return this;
        }

        @Override public Color getForeground() {
            return pill ? pillColor : (getFont().isBold() ? Theme.accentA() : Theme.text());
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hq(g);
            int w = getWidth(), h = getHeight();
            if (selected) {
                g.setColor(Theme.alpha(Theme.accentA(), 42));
                g.fillRect(0, 0, w, h);
            } else if (row % 2 == 1) {
                g.setColor(Theme.alpha(Theme.text(), Theme.isDark() ? 6 : 5));
                g.fillRect(0, 0, w, h);
            }
            g.setColor(Theme.alpha(Theme.border(), 160));
            g.drawLine(0, h - 1, w, h - 1);
            if (pill) {
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics();
                int pw = fm.stringWidth(getText()) + 22, ph = 26, px = 10, py = (h - ph) / 2;
                g.setColor(Theme.alpha(pillColor, 38));
                g.fill(new RoundRectangle2D.Float(px, py, pw, ph, ph, ph));
                g.setColor(Theme.alpha(pillColor, 120));
                g.draw(new RoundRectangle2D.Float(px, py, pw, ph, ph, ph));
                g.setColor(pillColor);
                g.drawString(getText(), px + 11, py + (ph + fm.getAscent() - fm.getDescent()) / 2);
            } else {
                g.dispose();
                super.paintComponent(g0);
                return;
            }
            g.dispose();
        }
    }

    private static class HeaderRenderer extends JLabel implements TableCellRenderer {
        HeaderRenderer() {
            setOpaque(false);
            setFont(Theme.font(Font.BOLD, 11.5f));
            setBorder(new EmptyBorder(0, 14, 0, 14));
        }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setText(v == null ? "" : v.toString().toUpperCase());
            return this;
        }
        @Override public Color getForeground() { return Theme.muted(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(Theme.border());
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Styles a JTable: flat rows, status pills (statusCol), accent-coloured column boldCol. Use -1 for none. */
    public static Scroll styledTable(JTable t, int statusCol, int boldCol) {
        t.setOpaque(false);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setRowHeight(48);
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFocusable(false);
        t.setDefaultRenderer(Object.class, new CellRenderer(statusCol, boldCol));
        t.setDefaultRenderer(Integer.class, new CellRenderer(statusCol, boldCol));
        JTableHeader hd = t.getTableHeader();
        hd.setReorderingAllowed(false);
        hd.setOpaque(false);
        hd.setDefaultRenderer(new HeaderRenderer());
        hd.setPreferredSize(new Dimension(100, 40));
        Scroll sc = new Scroll(t);
        JViewport headView = new JViewport();
        headView.setOpaque(false);
        headView.setView(hd);
        sc.setColumnHeader(headView);
        sc.setCorner(JScrollPane.UPPER_RIGHT_CORNER, panel(null));
        return sc;
    }
    // =====================================================================
    //  Photo + pill helpers
    // =====================================================================

    /** Dish photo with anti-aliased rounded corners (topOnly = only the top two corners). */
    public static java.awt.image.BufferedImage roundedPhoto(MenuItem item, int w, int h, int arc, boolean topOnly,
                                                            double zoom, double dpi) {
        int pw = Math.max(1, (int) Math.round(w * dpi)), ph = Math.max(1, (int) Math.round(h * dpi));
        java.awt.image.BufferedImage buf = new java.awt.image.BufferedImage(pw, ph, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buf.createGraphics();
        hq(g);
        g.scale(dpi, dpi);
        ImageStore.paint(g, item, 0, 0, w, h, zoom);
        // clear everything outside the rounded shape (anti-aliased edge)
        java.awt.geom.Area outside = new java.awt.geom.Area(new Rectangle(0, 0, w, h));
        java.awt.geom.Area shape;
        if (topOnly) {
            shape = new java.awt.geom.Area(new RoundRectangle2D.Float(0, 0, w, h + arc, arc, arc));
        } else {
            shape = new java.awt.geom.Area(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
        }
        outside.subtract(shape);
        g.setComposite(AlphaComposite.Clear);
        g.fill(outside);
        g.dispose();
        return buf;
    }

    /** Draws a small filled pill with text at (x, y); returns its width. */
    public static int pill(Graphics2D g, String text, int x, int y, Color bg, Color fg) {
        g.setFont(Theme.font(Font.BOLD, 11.5f));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 20, h = 24;
        g.setColor(bg);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
        g.setColor(fg);
        g.drawString(text, x + 10, y + (h + fm.getAscent() - fm.getDescent()) / 2);
        return w;
    }
}
