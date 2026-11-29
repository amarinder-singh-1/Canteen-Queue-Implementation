import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Small vector icon set drawn with Java2D, so no image files or emoji fonts are needed. */
public final class Icons {

    public enum Kind {
        CART, TRASH, PLUS, MINUS, SUN, MOON, LOGOUT, USER, CHEF, CHART, LOG, MENU, SHIELD,
        CLOCK, CHECK, SEARCH, IMAGE, RECEIPT, FLAME, PLAY, RESET, DOWNLOAD, CLOSE, BOX, LOCK, REFRESH
    }

    private Icons() { }

    private static void line(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static void rr(Graphics2D g, double x, double y, double w, double h, double r) {
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r, r));
    }

    /** Draws icon k inside the square (x, y, size, size). */
    public static void paint(Graphics2D g0, Kind k, double x, double y, double size, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        double s = size / 24.0;
        g.scale(s, s);
        g.setColor(c);
        g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (k) {
            case CART: {
                Path2D p = new Path2D.Double();
                p.moveTo(2.5, 3.5); p.lineTo(5.2, 3.5); p.lineTo(7.6, 15.2); p.lineTo(18.6, 15.2); p.lineTo(20.8, 7.2); p.lineTo(6, 7.2);
                g.draw(p);
                g.fill(new Ellipse2D.Double(7.4, 18.2, 3.2, 3.2));
                g.fill(new Ellipse2D.Double(16.2, 18.2, 3.2, 3.2));
                break;
            }
            case TRASH: {
                line(g, 4, 6.5, 20, 6.5);
                Path2D lid = new Path2D.Double();
                lid.moveTo(9, 6.5); lid.lineTo(9, 4); lid.lineTo(15, 4); lid.lineTo(15, 6.5);
                g.draw(lid);
                Path2D b = new Path2D.Double();
                b.moveTo(6, 6.5); b.lineTo(7, 19.5); b.quadTo(7.1, 21, 8.6, 21); b.lineTo(15.4, 21); b.quadTo(16.9, 21, 17, 19.5); b.lineTo(18, 6.5);
                g.draw(b);
                line(g, 10.2, 10.5, 10.2, 17); line(g, 13.8, 10.5, 13.8, 17);
                break;
            }
            case PLUS: line(g, 12, 5, 12, 19); line(g, 5, 12, 19, 12); break;
            case MINUS: line(g, 5, 12, 19, 12); break;
            case CLOSE: line(g, 6, 6, 18, 18); line(g, 18, 6, 6, 18); break;
            case CHECK: {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 12.5); p.lineTo(10, 17.5); p.lineTo(19, 7);
                g.draw(p);
                break;
            }
            case SUN: {
                g.draw(new Ellipse2D.Double(7.5, 7.5, 9, 9));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    line(g, 12 + 7.2 * Math.cos(a), 12 + 7.2 * Math.sin(a), 12 + 9.8 * Math.cos(a), 12 + 9.8 * Math.sin(a));
                }
                break;
            }
            case MOON: {
                Area a = new Area(new Ellipse2D.Double(4, 3, 16, 16));
                a.subtract(new Area(new Ellipse2D.Double(9, 0, 15, 15)));
                g.fill(a);
                break;
            }
            case LOGOUT: {
                Path2D p = new Path2D.Double();
                p.moveTo(10, 4); p.lineTo(6, 4); p.quadTo(4, 4, 4, 6); p.lineTo(4, 18); p.quadTo(4, 20, 6, 20); p.lineTo(10, 20);
                g.draw(p);
                line(g, 9, 12, 20, 12);
                Path2D h = new Path2D.Double();
                h.moveTo(16, 8); h.lineTo(20, 12); h.lineTo(16, 16);
                g.draw(h);
                break;
            }
            case USER: {
                g.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
                Path2D p = new Path2D.Double();
                p.moveTo(4.5, 21); p.quadTo(4.5, 14.5, 12, 14.5); p.quadTo(19.5, 14.5, 19.5, 21);
                g.draw(p);
                break;
            }
            case CHEF: {
                Path2D p = new Path2D.Double();
                p.moveTo(7, 13); p.curveTo(2.5, 13, 2.5, 6.5, 7.5, 6.5); p.curveTo(8.5, 2.5, 15.5, 2.5, 16.5, 6.5); p.curveTo(21.5, 6.5, 21.5, 13, 17, 13);
                g.draw(p);
                rr(g, 7, 13, 10, 7.5, 2);
                line(g, 7, 16.5, 17, 16.5);
                break;
            }
            case CHART: {
                g.fill(new RoundRectangle2D.Double(4.5, 12, 3.6, 8, 1.2, 1.2));
                g.fill(new RoundRectangle2D.Double(10.2, 5, 3.6, 15, 1.2, 1.2));
                g.fill(new RoundRectangle2D.Double(15.9, 9, 3.6, 11, 1.2, 1.2));
                break;
            }
            case LOG: {
                rr(g, 5, 3, 14, 18, 3);
                line(g, 8.5, 9, 15.5, 9); line(g, 8.5, 13, 15.5, 13); line(g, 8.5, 17, 12.5, 17);
                break;
            }
            case MENU: {
                rr(g, 4, 4, 6.5, 6.5, 2); rr(g, 13.5, 4, 6.5, 6.5, 2); rr(g, 4, 13.5, 6.5, 6.5, 2); rr(g, 13.5, 13.5, 6.5, 6.5, 2);
                break;
            }
            case SHIELD: {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3); p.lineTo(19.5, 6); p.lineTo(19.5, 12); p.quadTo(19.5, 18, 12, 21); p.quadTo(4.5, 18, 4.5, 12); p.lineTo(4.5, 6); p.closePath();
                g.draw(p);
                Path2D t = new Path2D.Double();
                t.moveTo(8.5, 12); t.lineTo(11, 14.5); t.lineTo(15.5, 9.5);
                g.draw(t);
                break;
            }
            case CLOCK: {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                Path2D p = new Path2D.Double();
                p.moveTo(12, 7); p.lineTo(12, 12); p.lineTo(15.5, 14);
                g.draw(p);
                break;
            }
            case SEARCH: {
                g.draw(new Ellipse2D.Double(4, 4, 12.5, 12.5));
                line(g, 14.8, 14.8, 20, 20);
                break;
            }
            case IMAGE: {
                rr(g, 3, 4.5, 18, 15, 3.5);
                g.fill(new Ellipse2D.Double(7, 8, 3.4, 3.4));
                Path2D p = new Path2D.Double();
                p.moveTo(3.5, 17); p.lineTo(9, 12.8); p.lineTo(13, 16); p.lineTo(16, 13.5); p.lineTo(20.5, 17.4);
                g.draw(p);
                break;
            }
            case RECEIPT: {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 3); p.lineTo(18, 3); p.lineTo(18, 21); p.lineTo(15.5, 19.2); p.lineTo(13, 21); p.lineTo(10.5, 19.2); p.lineTo(8, 21); p.lineTo(6, 19.2); p.closePath();
                g.draw(p);
                line(g, 9, 8, 15, 8); line(g, 9, 12, 15, 12);
                break;
            }
            case FLAME: {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 2.5); p.curveTo(13, 7, 18.5, 9, 18.5, 14.5); p.curveTo(18.5, 18.5, 15.5, 21.5, 12, 21.5);
                p.curveTo(8.5, 21.5, 5.5, 18.5, 5.5, 14.5); p.curveTo(5.5, 11.5, 7.5, 10, 8.5, 7.8); p.curveTo(9.5, 9, 10.2, 10, 10.8, 10.2); p.curveTo(11.8, 8, 11.5, 5, 12, 2.5);
                g.draw(p);
                break;
            }
            case PLAY: {
                Path2D p = new Path2D.Double();
                p.moveTo(8, 5); p.lineTo(19, 12); p.lineTo(8, 19); p.closePath();
                g.fill(p);
                break;
            }
            case RESET:
            case REFRESH: {
                g.draw(new Arc2D.Double(4, 4, 16, 16, 40, 280, Arc2D.OPEN));
                Path2D h = new Path2D.Double();
                h.moveTo(16.5, 1.8); h.lineTo(17.3, 5.6); h.lineTo(13.4, 6.2);
                g.draw(h);
                break;
            }
            case DOWNLOAD: {
                line(g, 12, 4, 12, 15);
                Path2D h = new Path2D.Double();
                h.moveTo(7, 10.5); h.lineTo(12, 15.5); h.lineTo(17, 10.5);
                g.draw(h);
                line(g, 5, 20, 19, 20);
                break;
            }
            case BOX: {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3); p.lineTo(20, 7.5); p.lineTo(20, 16.5); p.lineTo(12, 21); p.lineTo(4, 16.5); p.lineTo(4, 7.5); p.closePath();
                g.draw(p);
                line(g, 4, 7.5, 12, 12); line(g, 20, 7.5, 12, 12); line(g, 12, 12, 12, 21);
                break;
            }
            case LOCK: {
                rr(g, 5, 11, 14, 10, 3);
                Path2D p = new Path2D.Double();
                p.moveTo(8, 11); p.lineTo(8, 8); p.curveTo(8, 2.5, 16, 2.5, 16, 8); p.lineTo(16, 11);
                g.draw(p);
                g.fill(new Ellipse2D.Double(11, 14.5, 2, 2));
                break;
            }
            default: break;
        }
        g.dispose();
    }
}
