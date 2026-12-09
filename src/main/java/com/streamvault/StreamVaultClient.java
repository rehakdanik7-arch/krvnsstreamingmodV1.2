package com.streamvault;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.lwjgl.glfw.GLFW;

public class StreamVaultClient implements ClientModInitializer {
    private boolean middleWasDown, shiftWasDown, pendingOpen;

    @Override
    public void onInitializeClient() {
        StatsData.load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register(this::renderHud);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            try {
                if (!overlay) StatsData.onMessage(message.getString());
            } catch (Exception ignored) { }
        });
    }

    /** Open with middle-click or Right Shift. Checked every tick and every frame so taps are not missed. */
    private void poll(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long h = mc.getWindow().getHandle();
        boolean mid = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        boolean shift = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if ((mid && !middleWasDown) || (shift && !shiftWasDown)) pendingOpen = true;
        middleWasDown = mid;
        shiftWasDown = shift;
    }

    private void tick(MinecraftClient client) {
        try {
            poll(client);
            if (pendingOpen) {
                pendingOpen = false;
                if (client.currentScreen == null && client.player != null) client.setScreen(new VaultScreen());
            }
            AuctionState.tick(client);
        } catch (Exception ignored) { }
    }

    private void row(DrawContext ctx, TextRenderer tr, int x, int w, int y, String left, String right, int lc, int rc) {
        int room = w - 16 - tr.getWidth(right) - 6;
        Fx.txt(ctx, tr, tr.trimToWidth(left, Math.max(20, room)), x + 8, y, lc);
        Fx.rtxt(ctx, tr, right, x + w - 8, y, rc);
    }

    private void renderHud(DrawContext ctx, RenderTickCounter tickCounter) {
        try {
            draw(ctx);
        } catch (Exception ignored) { }
    }

    private void draw(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        poll(mc);
        if (mc.options.hudHidden || mc.player == null) return;

        Fx.Theme th = Fx.theme();
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();
        boolean auc = AuctionState.active || AuctionState.showEnded;
        boolean flash = !auc && StatsData.lastTx != null && now - StatsData.lastTxTime < 5000;
        int feedRows = auc ? Math.min(4, AuctionState.feed.size()) : 0;
        int rows = (StatsData.hud ? 4 : 0) + (flash ? 1 : 0) + (auc ? 2 + feedRows : 0);
        if (rows == 0) return;

        int w = 190, h = 11 + rows * 11 + (auc && StatsData.hud ? 4 : 0);
        int sw = ctx.getScaledWindowWidth();
        int x = StatsData.hudPos == 1 ? 6 : StatsData.hudPos == 2 ? sw - w - 6 : sw / 2 - w / 2;
        int y = 4;
        Fx.rrect(ctx, x - 1, y - 1, w + 2, h + 2, th.border);
        Fx.rrect(ctx, x, y, w, h, th.hudBg);
        Fx.flow(ctx, x + 2, y + 1, w - 4, 2);
        if (th.cute) {
            Fx.heart(ctx, x + w - 12, y + h - 7, 0xFFFF7AB8);
            Fx.sparkle(ctx, x + 6, y + h - 5, 0f, 0xFFFFFFFF);
        }
        int ty = y + 8;

        if (StatsData.hud) {
            double p = StatsData.profit();
            row(ctx, tr, x, w, ty, "Balance", StatsData.fmt(StatsData.balance()), th.sub, th.text);
            ty += 11;
            row(ctx, tr, x, w, ty, "Received", "+" + StatsData.fmt(StatsData.received), th.good, th.good);
            ty += 11;
            row(ctx, tr, x, w, ty, "Paid out", "-" + StatsData.fmt(StatsData.paidOut), th.bad, th.bad);
            ty += 11;
            int pc = p >= 0 ? th.good : th.bad;
            row(ctx, tr, x, w, ty, p >= 0 ? "PROFIT" : "DOWN", (p >= 0 ? "+" : "") + StatsData.fmt(p), pc, pc);
            ty += 11;
            if (auc) {
                ctx.fill(x + 8, ty, x + w - 8, ty + 1, th.line);
                ty += 4;
            }
        }
        if (flash) {
            StatsData.Tx t = StatsData.lastTx;
            String s = (t.in ? "+ " : "- ") + StatsData.fmt(t.amt) + (t.in ? " from " : " to ") + t.who;
            Fx.ctxt(ctx, tr, tr.trimToWidth(s, w - 12), x + w / 2, ty, t.in ? th.good : th.bad);
            ty += 11;
        }
        if (auc) {
            String what = AuctionState.amount + "x " + AuctionState.label + (AuctionState.testing ? " (TEST)" : "");
            if (AuctionState.active) {
                long left = AuctionState.remaining();
                row(ctx, tr, x, w, ty, what, AuctionState.time(left), th.text, left <= 10_000 ? th.bad : th.gold);
            } else {
                row(ctx, tr, x, w, ty, what, "ENDED", th.text, th.bad);
            }
            ty += 11;
            if (AuctionState.topName != null) {
                String lead = (AuctionState.active ? "Winning: " : "Winner: ") + AuctionState.topName;
                row(ctx, tr, x, w, ty, lead, StatsData.fmt(AuctionState.topBid), th.gold, th.gold);
            } else if (AuctionState.active) {
                row(ctx, tr, x, w, ty, "No bids yet", "min " + StatsData.fmt(AuctionState.startPrice), th.sub, th.sub);
            } else {
                row(ctx, tr, x, w, ty, "No bids", "", th.sub, th.sub);
            }
            ty += 11;

            int n = AuctionState.feed.size();
            for (int i = 0; i < feedRows; i++) {
                AuctionState.Bid b = AuctionState.feed.get(n - 1 - i);
                long age = now - b.time;
                if (age < 1800) {
                    int alpha = (int) (0x77 * (1 - age / 1800f));
                    Fx.rrect(ctx, x + 3, ty - 2, w - 6, 11, (alpha << 24) | (th.hover & 0xFFFFFF));
                }
                boolean lead = AuctionState.isLeader(b);
                String left = b.who + (lead ? "  LEAD" : "");
                row(ctx, tr, x, w, ty, left, StatsData.fmt(b.amt), lead ? th.gold : th.sub, lead ? th.gold : th.text);
                ty += 11;
            }
        }
    }
}
