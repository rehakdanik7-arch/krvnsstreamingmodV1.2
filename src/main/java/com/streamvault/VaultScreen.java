package com.streamvault;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Krvns Streaming Mod menu: Auction, Balance and Settings tabs. Default look: pink cream. */
public class VaultScreen extends Screen {
    private static final int COLS = 8, ROWS = 5, CELL = 19, PER = COLS * ROWS;
    private static final String[] HUD_POS = {"Top center", "Top left", "Top right"};
    private static int tab = 0;

    private static final class Btn {
        final int x, y, w, h, style, arg;
        final Supplier<String> label;
        final BooleanSupplier on;
        float hv, tv;

        Btn(int x, int y, int w, int h, Supplier<String> label, int style, BooleanSupplier on, int arg) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.style = style;
            this.on = on;
            this.arg = arg;
            this.tv = on != null && on.getAsBoolean() ? 1f : 0f;
        }
    }

    private final List<Btn> btns = new ArrayList<>();
    private final List<int[]> boxes = new ArrayList<>();
    private List<VaultItem> filtered = List.of();
    private int page, px, py, pw, ph, x0, x1;
    private TextFieldWidget search, priceField, customField, setField, amtField;
    private String status = "";
    private boolean resetArmed;
    private final long openedAt = System.currentTimeMillis();
    private long lastFrame = System.currentTimeMillis();
    private float dt, barY = -1;

    public VaultScreen() {
        super(Text.literal("Krvns Streaming Mod"));
    }

    // ---------- small helpers ----------
    private void t(DrawContext c, String s, int x, int y, int col) {
        Fx.txt(c, textRenderer, s, x, y, col);
    }

    private void ct(DrawContext c, String s, int cx, int y, int col) {
        Fx.ctxt(c, textRenderer, s, cx, y, col);
    }

    // ---------- data ----------
    private void applyFilter() {
        String q = search == null ? "" : search.getText().toLowerCase().trim();
        String qu = q.replace(' ', '_');
        List<VaultItem> out = new ArrayList<>();
        for (VaultItem v : VaultItem.all()) {
            if (q.isEmpty() || v.search.contains(q) || v.search.contains(qu)) out.add(v);
        }
        filtered = out;
        page = Math.min(page, maxPage());
    }

    private int maxPage() {
        return Math.max(0, (filtered.size() - 1) / PER);
    }

    // ---------- widgets ----------
    private void btn(int x, int y, int w, int h, Supplier<String> label, int style, BooleanSupplier on, Runnable action) {
        btn(x, y, w, h, label, style, on, 0, action);
    }

    private void btn(int x, int y, int w, int h, Supplier<String> label, int style, BooleanSupplier on, int arg, Runnable action) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), ignored -> action.run()).dimensions(x, y, w, h).build();
        b.setAlpha(0f);
        addDrawableChild(b);
        btns.add(new Btn(x, y, w, h, label, style, on, arg));
    }

    private TextFieldWidget field(int x, int y, int w, int h, String hint) {
        boxes.add(new int[]{x, y, w, h});
        TextFieldWidget f = new TextFieldWidget(textRenderer, x + 5, y + (h - 8) / 2, w - 10, 10, Text.literal(hint));
        f.setDrawsBackground(false);
        f.setPlaceholder(Text.literal(hint));
        addDrawableChild(f);
        return f;
    }

    private void rebuild() {
        clearChildren();
        init();
    }

    @Override
    protected void init() {
        btns.clear();
        boxes.clear();
        pw = Math.min(width - 12, 460);
        ph = Math.min(height - 12, 222);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        x0 = px + 90;
        x1 = x0 + 168;

        String[] names = {"Auction", "Balance", "Settings"};
        for (int i = 0; i < 3; i++) {
            int ti = i;
            btn(px + 7, py + 34 + 22 * i, 68, 18, () -> names[ti], 4, () -> tab == ti, () -> {
                tab = ti;
                status = "";
                resetArmed = false;
                rebuild();
            });
        }
        btn(px + 7, py + ph - 25, 68, 18, () -> "Close", 2, null, this::close);

        if (tab == 0) initAuction();
        else if (tab == 1) initBalance();
        else initSettings();
    }

    private void initAuction() {
        search = field(x0, py + 32, 152, 14, "Search items...");
        search.setChangedListener(s -> { page = 0; applyFilter(); });
        applyFilter();

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int idx = r * COLS + c;
                ButtonWidget cell = ButtonWidget.builder(Text.empty(), ignored -> pick(idx))
                        .dimensions(x0 + c * CELL, py + 50 + r * CELL, CELL - 1, CELL - 1).build();
                cell.setAlpha(0f);
                addDrawableChild(cell);
            }
        }
        btn(x0, py + 148, 44, 16, () -> "<", 0, null, () -> page = Math.max(0, page - 1));
        btn(x0 + 108, py + 148, 44, 16, () -> ">", 0, null, () -> page = Math.min(maxPage(), page + 1));

        btn(x1, py + 50, 18, 16, () -> "-", 0, null, () -> AuctionState.selAmount = Math.max(1, AuctionState.selAmount - 1));
        btn(x1 + 152, py + 50, 18, 16, () -> "+", 0, null,
                () -> AuctionState.selAmount = Math.min(AuctionState.selected().item.getMaxCount(), AuctionState.selAmount + 1));

        String[] tl = {"-1m", "-10s", "+10s", "+1m"};
        int[] td = {-60, -10, 10, 60};
        for (int i = 0; i < 4; i++) {
            int d = td[i];
            String lab = tl[i];
            btn(x1 + i * 43, py + 84, 40, 16, () -> lab, 0, null,
                    () -> AuctionState.selSeconds = Math.max(10, AuctionState.selSeconds + d));
        }

        priceField = field(x1, py + 116, 170, 14, "Min bid, e.g. 25k");
        priceField.setText(AuctionState.selPriceText);
        priceField.setChangedListener(s -> AuctionState.selPriceText = s);

        customField = field(x1, py + 144, 170, 14, "Custom name (optional)");
        customField.setMaxLength(32);
        customField.setText(AuctionState.selCustom);
        customField.setChangedListener(s -> AuctionState.selCustom = s);

        btn(x1, py + 162, 170, 16, () -> "Payments count as bids", 3,
                () -> AuctionState.countPayments, () -> AuctionState.countPayments = !AuctionState.countPayments);

        btn(x1, py + 182, 84, 18, () -> "START", 1, null, this::startAuction);
        btn(x1 + 86, py + 182, 84, 18, () -> "STOP", 2, null, () -> {
            AuctionState.stop();
            status = "Auction stopped.";
        });
        btn(x1, py + 202, 170, 16, () -> "TEST BIDS (fake, no money)", 0, null, this::startTest);
    }

    private void initBalance() {
        setField = field(x0, py + 112, 112, 14, "Real balance, e.g. 1.5m");
        btn(x0 + 116, py + 112, 36, 14, () -> "Set", 1, null, () -> {
            double v = StatsData.parse(setField.getText());
            if (v < 0) { status = "Try 5000, 25k or 1.5m."; return; }
            StatsData.start = v - StatsData.profit();
            StatsData.save();
            setField.setText("");
            status = "Balance set.";
        });

        amtField = field(x0, py + 134, 152, 14, "Manual amount (if a payment is missed)");
        btn(x0, py + 152, 74, 16, () -> "+ Received", 0, null, () -> manual(true));
        btn(x0 + 78, py + 152, 74, 16, () -> "- Paid out", 2, null, () -> manual(false));

        btn(x0, py + 172, 74, 16, () -> "Undo last", 0, null, () ->
                status = StatsData.undoLast() ? "Last entry undone." : "Nothing to undo.");
        btn(x0 + 78, py + 172, 74, 16, () -> resetArmed ? "Sure?" : "Reset run", 2, null, () -> {
            if (!resetArmed) { resetArmed = true; return; }
            StatsData.reset();
            resetArmed = false;
            status = "Run reset.";
        });
    }

    private void initSettings() {
        for (int i = 0; i < Fx.THEMES.length; i++) {
            int ti = i;
            btn(x0 + i * 21, py + 46, 19, 16, () -> "", 5, () -> StatsData.theme == ti, ti, () -> {
                StatsData.theme = ti;
                StatsData.save();
            });
        }
        btn(x0, py + 86, 152, 16, () -> "Show HUD", 3, () -> StatsData.hud, () -> {
            StatsData.hud = !StatsData.hud;
            StatsData.save();
        });
        btn(x0, py + 106, 152, 16, () -> "HUD position: " + HUD_POS[Math.floorMod(StatsData.hudPos, 3)], 0, null, () -> {
            StatsData.hudPos = (StatsData.hudPos + 1) % 3;
            StatsData.save();
        });
    }

    private void manual(boolean in) {
        double v = StatsData.parse(amtField.getText());
        if (v <= 0) { status = "Enter an amount like 5000 or 25k."; return; }
        StatsData.record(in, "manual", v);
        amtField.setText("");
        status = "";
    }

    private void pick(int idx) {
        int i = page * PER + idx;
        if (i < filtered.size()) {
            AuctionState.selItem = filtered.get(i);
            AuctionState.selAmount = Math.min(AuctionState.selAmount, AuctionState.selItem.item.getMaxCount());
        }
    }

    private double readPrice() {
        double price = StatsData.parse(AuctionState.selPriceText);
        if (price < 0) status = "Bad min bid. Try 5000, 25k or 1.5m.";
        return price;
    }

    private void startAuction() {
        if (AuctionState.active) { status = "Auction already running. Press STOP first."; return; }
        double price = readPrice();
        if (price < 0) return;
        AuctionState.start(price);
        close();
    }

    private void startTest() {
        if (AuctionState.active) { status = "Auction already running. Press STOP first."; return; }
        double price = readPrice();
        if (price < 0) return;
        AuctionState.startTest(price);
        close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // ---------- drawing ----------
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Fx.Theme th = Fx.theme();
        ctx.fill(0, 0, width, height, th.dim);
        Fx.rrect(ctx, px - 2, py - 2, pw + 4, ph + 4, th.border);
        Fx.rrect(ctx, px, py, pw, ph, th.bg);
        Fx.rrect(ctx, px, py, pw, 24, th.head);
        Fx.flow(ctx, px + 1, py + 23, pw - 2, 2);
        Fx.rrect(ctx, px + 3, py + 28, 79, ph - 31, th.side);
        Fx.rrect(ctx, px + 86, py + 28, pw - 89, ph - 31, th.content);

        int tx = th.cute ? px + 24 : px + 10;
        t(ctx, "Krvns Streaming Mod", tx, py + 8, th.text);
        t(ctx, "v1.2", tx + textRenderer.getWidth("Krvns Streaming Mod") + 6, py + 8, th.sub);

        // your logo + credit in the sidebar
        if (ph >= 200) {
            Logo.draw(ctx, px + 5, py + 106, 72, 40);
            ct(ctx, "by Krvns", px + 41, py + 150, th.sub);
        }

        if (th.cute) {
            Fx.drips(ctx, px + 2, py + 25, pw - 4, 0xFFFFFFFF);
            Fx.crown(ctx, px + 9, py + 9, 0xFFFFFFFF, th.accent);
            Fx.sparkle(ctx, px + pw - 70, py + 8, 0f, 0xFFFFFFFF);
            Fx.sparkle(ctx, px + pw - 42, py + 14, 1.7f, 0xFFFFFFFF);
            Fx.sparkle(ctx, px + pw - 16, py + 7, 3.1f, 0xFFFFFFFF);
            Fx.heart(ctx, px + pw - 30, py + 6, th.accent);
            Fx.sparkle(ctx, px + 14, py + ph - 50, 2.2f, th.accent);
            Fx.sparkle(ctx, px + pw - 14, py + ph - 14, 0.8f, th.accent);
        }

        for (int[] b : boxes) {
            Fx.rrect(ctx, b[0], b[1], b[2], b[3], th.field);
            ctx.fill(b[0] + 1, b[1] + b[3] - 1, b[0] + b[2] - 1, b[1] + b[3], th.accent);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        Fx.Theme th = Fx.theme();

        super.render(ctx, mouseX, mouseY, delta);
        if (tab == 0) paintAuction(ctx, mouseX, mouseY, th);
        else if (tab == 1) paintBalance(ctx, th);
        else paintSettings(ctx, th);
        paintButtons(ctx, mouseX, mouseY, th);

        // sliding tab marker
        float target = py + 34 + 22 * tab;
        if (barY < 0) barY = target;
        barY += (target - barY) * Math.min(1f, dt * 14f);
        ctx.fill(px + 7, (int) barY + 1, px + 9, (int) barY + 17, th.accent);

        if (!status.isEmpty()) {
            t(ctx, status, x0, py + ph - 14, th.cute ? th.bad : 0xFFFFC857);
        }

        // fade-in when the menu opens
        long age = now - openedAt;
        if (age < 220) {
            int alpha = (int) (255 * (1 - age / 220f));
            ctx.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, (alpha << 24) | (th.bg & 0xFFFFFF));
        }
    }

    private void paintButtons(DrawContext ctx, int mx, int my, Fx.Theme th) {
        for (Btn b : btns) {
            boolean hov = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
            boolean on = b.on != null && b.on.getAsBoolean();
            b.hv += ((hov ? 1f : 0f) - b.hv) * Math.min(1f, dt * 16f);
            b.tv += ((on ? 1f : 0f) - b.tv) * Math.min(1f, dt * 14f);
            String label = b.label.get();
            int ty = b.y + (b.h - 8) / 2 + 1;

            switch (b.style) {
                case 1 -> {
                    Fx.rrect(ctx, b.x, b.y, b.w, b.h, Fx.lerp(th.accent, th.hover, b.hv));
                    Fx.gloss(ctx, b.x, b.y, b.w);
                    Fx.txt(ctx, textRenderer, label, b.x + (b.w - textRenderer.getWidth(label)) / 2, ty, 0xFFFFFFFF, true);
                }
                case 2 -> {
                    Fx.rrect(ctx, b.x, b.y, b.w, b.h, Fx.lerp(th.dng, th.dngHov, b.hv));
                    Fx.gloss(ctx, b.x, b.y, b.w);
                    ct(ctx, label, b.x + b.w / 2, ty, th.dngText);
                }
                case 3 -> {
                    Fx.rrect(ctx, b.x, b.y, b.w, b.h, Fx.lerp(th.cell, th.cellHov, b.hv));
                    t(ctx, label, b.x + 8, ty, th.text);
                    int sx = b.x + b.w - 32, sy = b.y + (b.h - 10) / 2;
                    Fx.rrect(ctx, sx, sy, 24, 10, Fx.lerp(th.line, th.accent, b.tv));
                    ctx.fill(sx + 2 + (int) (b.tv * 14), sy + 2, sx + 10 + (int) (b.tv * 14), sy + 8, 0xFFFFFFFF);
                }
                case 4 -> {
                    int bg = Fx.lerp(th.side, th.btn, b.hv * 0.7f);
                    if (on) bg = Fx.lerp(th.btn, th.btnHov, 0.35f);
                    Fx.rrect(ctx, b.x, b.y, b.w, b.h, bg);
                    t(ctx, label, b.x + 10, ty, Fx.lerp(th.sub, th.text, Math.max(b.tv, b.hv * 0.6f)));
                }
                case 5 -> {
                    Fx.Theme sw = Fx.THEMES[b.arg];
                    Fx.rrect(ctx, b.x, b.y, b.w, b.h, th.bg);
                    ctx.fill(b.x + 2, b.y + 2, b.x + b.w / 2, b.y + b.h - 2, sw.a);
                    ctx.fill(b.x + b.w / 2, b.y + 2, b.x + b.w - 2, b.y + b.h - 2, sw.b);
                    if (on || hov) {
                        int c = on ? th.text : th.sub;
                        ctx.fill(b.x, b.y, b.x + b.w, b.y + 1, c);
                        ctx.fill(b.x, b.y + b.h - 1, b.x + b.w, b.y + b.h, c);
                        ctx.fill(b.x, b.y, b.x + 1, b.y + b.h, c);
                        ctx.fill(b.x + b.w - 1, b.y, b.x + b.w, b.y + b.h, c);
                    }
                }
                default -> {
                    Fx.rrect(ctx, b.x, b.y, b.w, b.h, Fx.lerp(th.btn, th.btnHov, b.hv));
                    Fx.gloss(ctx, b.x, b.y, b.w);
                    ct(ctx, label, b.x + b.w / 2, ty, th.text);
                }
            }
        }
    }

    private void paintAuction(DrawContext ctx, int mx, int my, Fx.Theme th) {
        VaultItem sel = AuctionState.selected();
        String hover = "";
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int x = x0 + c * CELL, y = py + 50 + r * CELL;
                int i = page * PER + r * COLS + c;
                boolean hov = mx >= x && mx < x + CELL - 1 && my >= y && my < y + CELL - 1;
                Fx.rrect(ctx, x, y, CELL - 1, CELL - 1, hov ? th.cellHov : th.cell);
                if (i >= filtered.size()) continue;
                VaultItem it = filtered.get(i);
                ctx.drawItem(new ItemStack(it.item), x + 1, y + 1);
                if (it.dot != 0) {
                    ctx.fill(x + CELL - 8, y + CELL - 8, x + CELL - 2, y + CELL - 2, 0xFF000000);
                    ctx.fill(x + CELL - 7, y + CELL - 7, x + CELL - 3, y + CELL - 3, it.dot);
                }
                if (it == sel) {
                    ctx.fill(x, y, x + CELL - 1, y + 1, th.accent);
                    ctx.fill(x, y + CELL - 2, x + CELL - 1, y + CELL - 1, th.accent);
                    ctx.fill(x, y, x + 1, y + CELL - 1, th.accent);
                    ctx.fill(x + CELL - 2, y, x + CELL - 1, y + CELL - 1, th.accent);
                }
                if (hov) hover = it.label;
            }
        }
        ct(ctx, (page + 1) + " / " + (maxPage() + 1), x0 + 76, py + 152, th.sub);
        if (!hover.isEmpty()) t(ctx, hover, x0, py + 170, th.sub);
        if (filtered.isEmpty()) t(ctx, "No items match.", x0 + 4, py + 56, th.sub);

        ctx.drawItem(new ItemStack(sel.item), x1, py + 30);
        t(ctx, textRenderer.trimToWidth(sel.label, 146), x1 + 20, py + 34, th.text);
        ct(ctx, "Amount: " + AuctionState.selAmount, x1 + 85, py + 54, th.text);
        ct(ctx, "Timer: " + AuctionState.time(AuctionState.selSeconds * 1000L), x1 + 85, py + 72, th.gold);
        t(ctx, "Min bid (5000 / 25k / 1.5m)", x1, py + 105, th.sub);
        if (AuctionState.active) {
            t(ctx, "LIVE " + AuctionState.time(AuctionState.remaining()), x0, py + 186, th.good);
        }
    }

    private void paintBalance(DrawContext ctx, Fx.Theme th) {
        int right = x0 + 152;
        line(ctx, py + 34, "Start balance", StatsData.fmt(StatsData.start), th.sub, th.text, right);
        line(ctx, py + 46, "+ Received", StatsData.fmt(StatsData.received), th.good, th.good, right);
        line(ctx, py + 58, "- Paid out", StatsData.fmt(StatsData.paidOut), th.bad, th.bad, right);
        ctx.fill(x0, py + 70, right, py + 71, th.line);
        line(ctx, py + 75, "= Balance", StatsData.fmt(StatsData.balance()), th.text, th.text, right);
        double p = StatsData.profit();
        int pc = p >= 0 ? th.good : th.bad;
        line(ctx, py + 88, p >= 0 ? "PROFIT" : "DOWN", (p >= 0 ? "+" : "") + StatsData.fmt(p), pc, pc, right);
        t(ctx, "Set to your real balance:", x0, py + 101, th.sub);

        t(ctx, "Recent payments", x1, py + 34, th.sub);
        int n = StatsData.history.size();
        for (int i = 0; i < Math.min(7, n); i++) {
            StatsData.Tx tx = StatsData.history.get(n - 1 - i);
            String s = (tx.in ? "+ " : "- ") + StatsData.fmt(tx.amt) + "  " + tx.who;
            t(ctx, textRenderer.trimToWidth(s, 168), x1, py + 46 + i * 11, tx.in ? th.good : th.bad);
        }
        if (n == 0) t(ctx, "Waiting for payments...", x1, py + 46, th.sub);
        if (!StatsData.unmatched.isEmpty()) {
            t(ctx, "Didn't understand:", x1, py + 128, th.gold);
            String u = StatsData.unmatched;
            t(ctx, u.substring(0, Math.min(34, u.length())), x1, py + 139, th.sub);
            if (u.length() > 34) t(ctx, u.substring(34, Math.min(68, u.length())), x1, py + 150, th.sub);
        }
    }

    private void paintSettings(DrawContext ctx, Fx.Theme th) {
        t(ctx, "Theme: " + th.name, x0, py + 34, th.sub);
        t(ctx, "HUD", x0, py + 74, th.sub);
        String[] info = {
                "Open menu: Middle-click or Right Shift",
                "Payments are read from chat by themselves.",
                "Nothing is ever typed in chat for you.",
                "Try it: Auction tab > TEST BIDS."
        };
        for (int i = 0; i < info.length; i++) {
            t(ctx, textRenderer.trimToWidth(info[i], 250), x0, py + 134 + i * 11, i == 0 ? th.text : th.sub);
        }

        t(ctx, "Past auctions", x1, py + 34, th.sub);
        int n = AuctionState.results.size();
        for (int i = 0; i < Math.min(5, n); i++) {
            String[] r = AuctionState.results.get(n - 1 - i);
            int y = py + 46 + i * 24;
            t(ctx, textRenderer.trimToWidth(r[0], 168), x1, y, th.text);
            t(ctx, textRenderer.trimToWidth(r[2].isEmpty() ? r[1] : r[1] + "  " + r[2], 168), x1, y + 10,
                    r[2].isEmpty() ? th.sub : th.gold);
        }
        if (n == 0) t(ctx, "None yet.", x1, py + 46, th.sub);
    }

    private void line(DrawContext ctx, int y, String l, String r, int lc, int rc, int right) {
        t(ctx, l, x0, y, lc);
        Fx.rtxt(ctx, textRenderer, r, right, y, rc);
    }
}
