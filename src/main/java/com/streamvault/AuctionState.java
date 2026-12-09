package com.streamvault;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.List;

/** The current auction. Payments you receive while it runs count as bids. Never sends chat. */
public final class AuctionState {
    public static class Bid {
        public String who;
        public double amt;
        public long time;
    }

    // remembered setup choices
    public static VaultItem selItem;
    public static String selCustom = "";
    public static int selAmount = 1;
    public static int selSeconds = 60;
    public static String selPriceText = "1000";
    public static boolean countPayments = true;

    // running auction
    public static boolean active, showEnded, testing;
    public static Item item;
    public static String label = "";
    public static int amount = 1;
    public static double startPrice, topBid;
    public static String topName;
    public static long endMillis, endedAt, startedAt;
    public static final List<Bid> feed = new ArrayList<>();
    public static final List<String[]> results = new ArrayList<>();
    private static int testStep;

    // fake bids for the TEST button: {fraction of the timer, amount}
    private static final double[][] TEST_BIDS = {{0.10, 1e5}, {0.25, 1e6}, {0.45, 2e7}, {0.70, 1e8}};
    private static final String[] TEST_NAMES = {"Steve", "Alex", "Notch", "Herobrine"};

    private AuctionState() { }

    public static VaultItem selected() {
        if (selItem == null) selItem = VaultItem.defaultItem();
        return selItem;
    }

    public static String time(long millis) {
        long s = Math.max(0, (millis + 999) / 1000);
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    public static long remaining() {
        return Math.max(0, endMillis - System.currentTimeMillis());
    }

    public static void start(double price) {
        begin(price, false);
    }

    public static void startTest(double price) {
        begin(price, true);
    }

    private static void begin(double price, boolean test) {
        VaultItem v = selected();
        item = v.item;
        label = selCustom.trim().isEmpty() ? v.label : selCustom.trim();
        amount = selAmount;
        startPrice = price;
        topBid = 0;
        topName = null;
        feed.clear();
        testing = test;
        testStep = 0;
        startedAt = System.currentTimeMillis();
        endMillis = startedAt + selSeconds * 1000L;
        active = true;
        showEnded = false;
    }

    public static void stop() {
        active = false;
        showEnded = false;
        testing = false;
    }

    /** Called for every payment you receive. */
    public static void onPayment(String who, double amt) {
        if (!active || !countPayments || testing) return;
        addBid(who, amt);
    }

    private static void addBid(String who, double amt) {
        Bid b = new Bid();
        b.who = who;
        b.amt = amt;
        b.time = System.currentTimeMillis();
        feed.add(b);
        while (feed.size() > 20) feed.remove(0);
        if (amt >= startPrice && amt > topBid) {
            topBid = amt;
            topName = who;
        }
    }

    public static boolean isLeader(Bid b) {
        return topName != null && b.who.equals(topName) && b.amt == topBid;
    }

    public static void tick(MinecraftClient c) {
        long now = System.currentTimeMillis();
        if (active) {
            if (testing) {
                double elapsed = (double) (now - startedAt) / (endMillis - startedAt);
                while (testStep < TEST_BIDS.length && elapsed >= TEST_BIDS[testStep][0]) {
                    addBid(TEST_NAMES[testStep], TEST_BIDS[testStep][1]);
                    testStep++;
                }
            }
            if (endMillis - now <= 0) {
                active = false;
                showEnded = true;
                endedAt = now;
                if (!testing) {
                    results.add(new String[]{amount + "x " + label,
                            topName == null ? "No bids" : topName,
                            topName == null ? "" : StatsData.fmt(topBid)});
                    while (results.size() > 10) results.remove(0);
                }
            }
        } else if (showEnded && now - endedAt > 20_000) {
            showEnded = false;
            testing = false;
        }
    }
}
