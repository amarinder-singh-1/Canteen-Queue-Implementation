import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Central place for colours, fonts and the dark / light switch.
 * Every custom component asks Theme for its colours while painting, so flipping
 * the mode and repainting the window restyles the whole app.
 */
public final class Theme {

    /** Who is signed in. Each role gets its own accent colour so the areas look clearly different. */
    public enum Role { STUDENT, KITCHEN, ADMIN }

    private static boolean dark = true;
    private static Role role = Role.STUDENT;
    private static final List<Runnable> LISTENERS = new ArrayList<>();
    private static final Map<String, Font> FONTS = new HashMap<>();
    private static final String FAMILY;
    private static final String RUPEE;

    static {
        Set<String> have = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] prefer = {"Segoe UI", "SF Pro Display", "Helvetica Neue", "Inter", "Roboto", "Noto Sans", "Ubuntu", "DejaVu Sans"};
        String chosen = Font.SANS_SERIF;
        for (String f : prefer) {
            if (have.contains(f)) { chosen = f; break; }
        }
        FAMILY = chosen;
        RUPEE = new Font(FAMILY, Font.PLAIN, 12).canDisplay('\u20B9') ? "\u20B9" : "Rs.";
    }

    private Theme() { }

    // ---------------- mode / role ----------------
    public static boolean isDark() { return dark; }
    public static void setDark(boolean d) {
        dark = d;
        for (Runnable r : new ArrayList<>(LISTENERS)) r.run();
    }
    public static void toggle() { setDark(!dark); }
    public static void addListener(Runnable r) { LISTENERS.add(r); }
    public static Role role() { return role; }
    public static void setRole(Role r) { role = r; }

    // ---------------- palette ----------------
    private static Color pick(int d, int l) { return new Color(dark ? d : l); }

    public static Color bg()       { return pick(0x090B12, 0xF2F3F8); }
    public static Color bgAlt()    { return pick(0x0F121B, 0xE9EBF4); }
    public static Color surface()  { return pick(0x141824, 0xFFFFFF); }
    public static Color surface2() { return pick(0x1C2132, 0xF0F2F9); }
    public static Color border()   { return pick(0x272D40, 0xE1E5F0); }
    public static Color text()     { return pick(0xF3F5FB, 0x141829); }
    public static Color muted()    { return pick(0x929AB1, 0x646C84); }
    public static Color faint()    { return pick(0x5A6178, 0xA0A7BC); }
    public static Color success()  { return pick(0x2FD37B, 0x16A862); }
    public static Color warn()     { return pick(0xFFB52E, 0xE09100); }
    public static Color danger()   { return pick(0xFF5C70, 0xE23A52); }
    public static Color info()     { return pick(0x58A6FF, 0x2D7FE0); }

    public static Color accentA() {
        switch (role) {
            case ADMIN:   return new Color(0x7B6CFF);
            case KITCHEN: return new Color(0xFFB62E);
            default:      return new Color(0xFF8A3D);
        }
    }
    public static Color accentB() {
        switch (role) {
            case ADMIN:   return new Color(0x2EC6FF);
            case KITCHEN: return new Color(0xFF5E3A);
            default:      return new Color(0xFF4E7A);
        }
    }

    public static Color statusColor(OrderStatus s) {
        switch (s) {
            case PLACED:    return warn();
            case PREPARING: return new Color(0xFF8A3D);
            case READY:     return success();
            case COLLECTED: return info();
            default:        return danger();
        }
    }

    // ---------------- fonts ----------------
    public static Font font(int style, float size) {
        String key = style + "/" + size;
        Font f = FONTS.get(key);
        if (f == null) {
            f = new Font(FAMILY, style, 12).deriveFont(size);
            FONTS.put(key, f);
        }
        return f;
    }

    // ---------------- helpers ----------------
    public static String money(double v) {
        if (v == Math.rint(v)) return RUPEE + String.format(Locale.US, "%.0f", v);
        return RUPEE + String.format(Locale.US, "%.2f", v);
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
