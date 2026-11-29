import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads the dish photos from the images/ folder (file name = item name, lower case, with _ for spaces,
 * e.g. "Veg Thali" -> images/veg_thali.jpg). An item without a photo gets a generated placeholder.
 * To change a photo, just replace the file in the images folder (or pick one when adding an item).
 */
public final class ImageStore {
    private static final File DIR = new File("images");
    private static final Map<String, BufferedImage> RAW = new HashMap<>();
    private static final Map<String, BufferedImage> FIT = new HashMap<>();

    private ImageStore() { }

    public static String slug(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    private static BufferedImage raw(MenuItem item) {
        String key = slug(item.getName());
        BufferedImage img = RAW.get(key);
        if (img == null) {
            img = readFile(key);
            if (img == null) img = placeholder(item);
            RAW.put(key, img);
        }
        return img;
    }

    private static BufferedImage readFile(String slug) {
        for (String ext : new String[]{".jpg", ".jpeg", ".png"}) {
            File f = new File(DIR, slug + ext);
            if (f.isFile()) {
                try {
                    BufferedImage i = ImageIO.read(f);
                    if (i != null) return i;
                } catch (IOException ignored) {
                    // fall through to the placeholder
                }
            }
        }
        return null;
    }

    public static boolean hasPhoto(MenuItem item) {
        return readFile(slug(item.getName())) != null;
    }

    // Generated picture for items that have no photo yet
    private static BufferedImage placeholder(MenuItem item) {
        int w = 640, h = 420;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Ui.hq(g);
        float hue = (Math.abs(item.getCategory().hashCode()) % 360) / 360f;
        Color c1 = Color.getHSBColor(hue, 0.55f, 0.95f);
        Color c2 = Color.getHSBColor((hue + 0.12f) % 1f, 0.75f, 0.55f);
        g.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(255, 255, 255, 40));
        g.fillOval(-80, -120, 420, 420);
        g.fillOval(360, 160, 360, 360);
        String letter = item.getName().isEmpty() ? "?" : item.getName().substring(0, 1).toUpperCase();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 190));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(255, 255, 255, 215));
        g.drawString(letter, (w - fm.stringWidth(letter)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
        g.dispose();
        return img;
    }

    // Picture cropped to fill exactly w x h pixels (cached, smooth down-scaling)
    private static BufferedImage fit(MenuItem item, int w, int h) {
        String key = slug(item.getName()) + "@" + w + "x" + h;
        BufferedImage out = FIT.get(key);
        if (out != null) return out;
        BufferedImage src = raw(item);
        double sc = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = Math.max(w, (int) Math.ceil(src.getWidth() * sc));
        int sh = Math.max(h, (int) Math.ceil(src.getHeight() * sc));
        BufferedImage scaled = scaleSmooth(src, sw, sh);
        out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(scaled, -(sw - w) / 2, -(sh - h) / 2, null);
        g.dispose();
        FIT.put(key, out);
        return out;
    }

    private static BufferedImage scaleSmooth(BufferedImage src, int w, int h) {
        BufferedImage cur = src;
        int cw = cur.getWidth(), ch = cur.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) {
            cw /= 2;
            ch /= 2;
            cur = step(cur, cw, ch);
        }
        return step(cur, w, h);
    }

    private static BufferedImage step(BufferedImage src, int w, int h) {
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }

    /** Draws the dish photo into the box (x, y, w, h). zoom > 1 zooms in around the centre. */
    public static void paint(Graphics2D g, MenuItem item, int x, int y, int w, int h, double zoom) {
        double dpi = Math.max(1.0, g.getTransform().getScaleX());
        BufferedImage img = fit(item, (int) Math.round(w * dpi), (int) Math.round(h * dpi));
        int dw = (int) Math.round(w * zoom), dh = (int) Math.round(h * zoom);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(img, x - (dw - w) / 2, y - (dh - h) / 2, dw, dh, null);
    }

    /** Copies a photo chosen by the admin into the images folder as <item name>.jpg. */
    public static void saveCustom(String itemName, File source) throws IOException {
        BufferedImage src = ImageIO.read(source);
        if (src == null) throw new IOException("That file is not a readable picture (use JPG or PNG).");
        int w = Math.min(800, src.getWidth());
        int h = Math.max(1, (int) Math.round(src.getHeight() * (w / (double) src.getWidth())));
        BufferedImage out = scaleSmooth(src, w, h);
        if (!DIR.exists() && !DIR.mkdirs()) throw new IOException("Could not create the images folder.");
        String slug = slug(itemName);
        for (String ext : new String[]{".jpg", ".jpeg", ".png"}) new File(DIR, slug + ext).delete();
        ImageIO.write(out, "jpg", new File(DIR, slug + ".jpg"));
        RAW.remove(slug);
        FIT.keySet().removeIf(k -> k.startsWith(slug + "@"));
    }
}
