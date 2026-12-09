package com.streamvault;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Color themes plus drawing helpers (text, rounded boxes, sparkles, drips). */
public final class Fx {
    public static final class Theme {
        public String name;
        public boolean cute;   // light pink "cream" look with sparkles and drips
        public int a, b, accent, hover, bg, head, side, content, field, cell, cellHov, btn, btnHov,
                text, sub, line, border, good, bad, gold, dng, dngHov, dngText, hudBg, dim;
    }

    private static Theme dark(String name, int a, int b, int accent, int hover) {
        Theme t = new Theme();
        t.name = name; t.cute = false;
        t.a = a; t.b = b; t.accent = accent; t.hover = hover;
        t.bg = 0xFF0F0F18; t.head = 0xFF14141F; t.side = 0xFF121220; t.content = 0xFF131322;
        t.field = 0xFF1C1C2E; t.cell = 0xFF1C1C2E; t.cellHov = 0xFF34344A;
        t.btn = 0xFF2A2A3C; t.btnHov = 0xFF3A3A52;
        t.text = 0xFFFFFFFF; t.sub = 0xFF9A9AB0; t.line = 0xFF2A2A44; t.border = 0xFF3A3A60;
        t.good = 0xFF3DDC84; t.bad = 0xFFFF4D5A; t.gold = 0xFFFFD25A;
        t.dng = 0xFF45222B; t.dngHov = 0xFF5E2631; t.dngText = 0xFFFF8A95;
        t.hudBg = 0xCC0F0F18; t.dim = 0xA0000000;
        return t;
    }

    private static Theme cream() {
        Theme t = new Theme();
        t.name = "Cream"; t.cute = true;
        t.a = 0xFFFFFFFF; t.b = 0xFFFF69B4; t.accent = 0xFFFF5FA8; t.hover = 0xFFFF82BC;
        t.bg = 0xFFFFEAF4; t.head = 0xFFFFC9E3; t.side = 0xFFFFDCEC; t.content = 0xFFFFF6FA;
        t.field = 0xFF5E2342; t.cell = 0xFFFFE6F1; t.cellHov = 0xFFFFCFE5;
        t.btn = 0xFFFFC2DF; t.btnHov = 0xFFFFA8D2;
        t.text = 0xFF8A1F55; t.sub = 0xFFB8688F; t.line = 0xFFFFB0D3; t.border = 0xFFFF6FB0;
        t.good = 0xFF1E9E5C; t.bad = 0xFFD6335F; t.gold = 0xFFC77D0A;
        t.dng = 0xFFFFB3C6; t.dngHov = 0xFFFF98B2; t.dngText = 0xFFB01E45;
        t.hudBg = 0xEBFFEAF4; t.dim = 0x70FF8AC4;
        return t;
    }

    public static final Theme[] THEMES = {
            cream(),
            dark("Midnight", 0xFF3DE0FF, 0xFFB04CFF, 0xFF6A4CF0, 0xFF8F7BFF),
            dark("Blush", 0xFFFFB6DB, 0xFFFF5FA8, 0xFFE0488F, 0xFFF26CA6),
            dark("Ocean", 0xFF2D9CFF, 0xFF00E5FF, 0xFF1F7AE0, 0xFF4A9BF5),
            dark("Matcha", 0xFF39FF88, 0xFF00C2A8, 0xFF1FBF6A, 0xFF3DE08A),
            dark("Sunset", 0xFFFF8A3D, 0xFFFF3D81, 0xFFE0486A, 0xFFF26C88),
            dark("Mono", 0xFFFFFFFF, 0xFF8888AA, 0xFF5A5A78, 0xFF7C7C9C)
    };

    private Fx() { }

    public static Theme theme() {
        return THEMES[Math.floorMod(StatsData.theme, THEMES.length)];
    }

    // ---------- text ----------
    public static void txt(DrawContext c, TextRenderer tr, String s, int x, int y, int col, boolean shadow) {
        c.drawText(tr, Text.literal(s), x, y, col, shadow);
    }

    public static void txt(DrawContext c, TextRenderer tr, String s, int x, int y, int col) {
        txt(c, tr, s, x, y, col, !theme().cute);
    }

    public static void ctxt(DrawContext c, TextRenderer tr, String s, int cx, int y, int col) {
        txt(c, tr, s, cx - tr.getWidth(s) / 2, y, col);
    }

    public static void rtxt(DrawContext c, TextRenderer tr, String s, int right, int y, int col) {
        txt(c, tr, s, right - tr.getWidth(s), y, col);
    }

    // ---------- shapes ----------
    /** Rounded box (2px corners). */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 2, y, x + w - 2, y + h, col);
        c.fill(x + 1, y + 1, x + 2, y + h - 1, col);
        c.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, col);
        c.fill(x, y + 2, x + 1, y + h - 2, col);
        c.fill(x + w - 1, y + 2, x + w, y + h - 2, col);
    }

    /** Soft shine along the top edge of a button. */
    public static void gloss(DrawContext c, int x, int y, int w) {
        c.fill(x + 3, y + 1, x + w - 3, y + 2, theme().cute ? 0x99FFFFFF : 0x22FFFFFF);
    }

    /** Animated two-color strip in the current theme. */
    public static void flow(DrawContext c, int x, int y, int w, int h) {
        long t = System.currentTimeMillis();
        Theme th = theme();
        for (int i = 0; i < w; i += 2) {
            float k = (float) (0.5 + 0.5 * Math.sin(t * 0.002 + i * 0.02));
            c.fill(x + i, y, Math.min(x + i + 2, x + w), y + h, lerp(th.a, th.b, k));
        }
    }

    public static int lerp(int a, int b, float k) {
        k = Math.max(0f, Math.min(1f, k));
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * k), g = (int) (ag + (bg - ag) * k), bl = (int) (ab + (bb - ab) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    // ---------- cute decorations ----------
    public static void sparkle(DrawContext c, int x, int y, float phase, int col) {
        double s = Math.sin(System.currentTimeMillis() * 0.003 + phase);
        int n = s > 0.7 ? 3 : s > 0.2 ? 2 : 0;
        c.fill(x, y, x + 1, y + 1, (col & 0x00FFFFFF) | 0x99000000);
        if (n > 0) {
            c.fill(x - n, y, x + n + 1, y + 1, col);
            c.fill(x, y - n, x + 1, y + n + 1, col);
        }
    }

    public static void heart(DrawContext c, int x, int y, int col) {
        c.fill(x + 1, y, x + 2, y + 1, col);
        c.fill(x + 3, y, x + 4, y + 1, col);
        c.fill(x, y + 1, x + 5, y + 2, col);
        c.fill(x + 1, y + 2, x + 4, y + 3, col);
        c.fill(x + 2, y + 3, x + 3, y + 4, col);
    }

    public static void crown(DrawContext c, int x, int y, int col, int gem) {
        c.fill(x, y, x + 1, y + 3, col);
        c.fill(x + 4, y - 1, x + 5, y + 3, col);
        c.fill(x + 8, y, x + 9, y + 3, col);
        c.fill(x + 1, y + 1, x + 2, y + 3, col);
        c.fill(x + 3, y + 1, x + 4, y + 3, col);
        c.fill(x + 5, y + 1, x + 6, y + 3, col);
        c.fill(x + 7, y + 1, x + 8, y + 3, col);
        c.fill(x, y + 3, x + 9, y + 6, col);
        c.fill(x + 4, y + 4, x + 5, y + 5, gem);
    }

    /** Little milk drips hanging from a line, slowly stretching. */
    public static void drips(DrawContext c, int x, int y, int w, int col) {
        long t = System.currentTimeMillis();
        for (int i = 8; i < w - 8; i += 17) {
            int len = 3 + (int) (3 * (0.5 + 0.5 * Math.sin(t * 0.0018 + i * 0.7)));
            c.fill(x + i, y, x + i + 3, y + len, col);
            c.fill(x + i + 1, y + len, x + i + 2, y + len + 1, col);
        }
    }
}
