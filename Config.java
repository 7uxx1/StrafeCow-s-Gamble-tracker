package com.donuttracker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Config {
    /** One chat-matching rule. Needs a named group "amount"; optional group "name". */
    public static class Rule {
        public String category;
        public String regex;
        public boolean enabled = true;
        public Rule() {}
        public Rule(String category, String regex) { this.category = category; this.regex = regex; }
    }

    // ---- Profit HUD ----
    public boolean hudEnabled = true;
    public int hudX = 6, hudY = 6;
    public float hudScale = 1.0f;
    public float hudBgOpacity = 0.55f;
    public int cfgVersion = 0;
    public int timeMode = 1;          // 0 session, 1 today, 2 lifetime
    public String titleText = "PROFIT OF THE DAY";
    public int bgStyle = 0;           // Dark, Gradient, Frosted, Tinted, Custom, None
    public int borderStyle = 0;       // Bar, Outline, None
    public String bgCustom = "#101018";
    public int theme = 0;             // accent colour index
    public boolean showName = true;
    public String displayName = "StrafeCow";
    public boolean showHead = true;
    public boolean showBreakdown = true;
    public boolean showRate = true;   // session timer + profit per hour
    public boolean showTally = true;
    public boolean showLast = true;
    public boolean showChange = true; // floating +/- numbers
    public boolean fullNumbers = false;

    // ---- Giveaway HUD ----
    public boolean giveawayHudEnabled = true;
    public int giveawayHudX = -1;     // -1 = centred
    public int giveawayHudY = 6;
    public float giveawayHudScale = 1.0f;

    // ---- Tracking ----
    public boolean trackPay = true, trackAuction = true, trackOrders = true;
    public List<Rule> rules = defaultRules();
    public boolean debugChat = false;

    // ---- Big payment popup ----
    public boolean popupEnabled = true;
    public double popupThreshold = 250_000_000d;
    public float popupSeconds = 6f;

    // ---- Saved totals (signed: profit is positive, costs are negative) ----
    public double[] lifetimeAmt = new double[Category.values().length];
    public int[] lifetimeCnt = new int[Category.values().length];
    public double[] dayAmt = new double[Category.values().length];
    public int[] dayCnt = new int[Category.values().length];
    public String dayKey = "";

    // ---- Giveaway / stream chat ----
    public String giveawayKeyword = "!strafecow";
    public String twitchChannel = "";
    public String youtubeVideoId = "";
    public String youtubeApiKey = "";
    public boolean bridgeEnabled = true;
    public int bridgePort = 8765;
    public boolean announceInChat = true;
    public String chatPrefix = "[Giveaway] ";
    public int chatCooldownMs = 1800;
    public int maxGamePlayers = 10;
    public int hideSeconds = 60;
    public int seekSeconds = 180;

    // ---------------------------------------------------------------- default chat rules
    private static final String AMT = "\\$(?<amount>[\\d,.]*\\d[kKmMbBtT]?)(?![A-Za-z])";
    private static final String PFX = "^(?:\\[[^\\]]*\\]\\s*)?";

    /** Only the payment lines are confirmed wording; auction/order lines are best guesses - tune with /dt log. */
    public static List<Rule> defaultRules() {
        List<Rule> r = new ArrayList<>();
        r.add(new Rule("PAY_IN", PFX + "(?<name>\\w{3,16}) (?:paid|sent) you " + AMT));
        r.add(new Rule("PAY_OUT", "^You (?:paid|sent) (?<name>\\w{3,16}) " + AMT));
        r.add(new Rule("AH_SELL", PFX + "(?<name>\\w{3,16}) (?:bought|purchased) your .*? for " + AMT));
        r.add(new Rule("AH_SELL", "^You sold .*? for " + AMT));
        r.add(new Rule("AH_BUY", "^You (?:bought|purchased) .*? for " + AMT));
        r.add(new Rule("ORDER_PLACE", "^You (?:placed|created) (?:an? )?(?:buy )?order.*?" + AMT));
        r.add(new Rule("ORDER_FILL", "^You (?:filled|fulfilled|completed) .*?order.*?" + AMT));
        r.add(new Rule("ORDER_REFUND", "^(?:Your )?order.*?cancel+ed.*?refund.*?" + AMT));
        return r;
    }

    // ---------------------------------------------------------------- load / save
    private static Config inst = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("donuttracker.json");
    }

    public static Config get() { return inst; }

    private void fix() {
        int n = Category.values().length;
        lifetimeAmt = lifetimeAmt == null ? new double[n] : Arrays.copyOf(lifetimeAmt, n);
        dayAmt = dayAmt == null ? new double[n] : Arrays.copyOf(dayAmt, n);
        lifetimeCnt = lifetimeCnt == null ? new int[n] : Arrays.copyOf(lifetimeCnt, n);
        dayCnt = dayCnt == null ? new int[n] : Arrays.copyOf(dayCnt, n);
        if (rules == null || rules.isEmpty()) rules = defaultRules();
        if (displayName == null) displayName = "StrafeCow";
        if (dayKey == null) dayKey = "";
        if (titleText == null) titleText = "PROFIT OF THE DAY";
        if (bgCustom == null) bgCustom = "#101018";
        if (cfgVersion < 2) {
            cfgVersion = 2;
            timeMode = 1;
            if ("!7uxx".equalsIgnoreCase(giveawayKeyword)) giveawayKeyword = "!strafecow";
        }
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Config c = GSON.fromJson(Files.readString(p), Config.class);
                if (c != null) inst = c;
            }
        } catch (Exception e) {
            DonutTrackerClient.LOGGER.error("Failed to load config", e);
        }
        inst.fix();
        save();
    }

    public static synchronized void save() {
        try {
            Files.writeString(path(), GSON.toJson(inst));
        } catch (IOException e) {
            DonutTrackerClient.LOGGER.error("Failed to save config", e);
        }
    }
}
