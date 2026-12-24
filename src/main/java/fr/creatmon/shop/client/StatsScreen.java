package fr.creatmon.shop.client;

import fr.creatmon.shop.network.PassSyncPacket;
import fr.creatmon.shop.network.StatsSyncPacket;
import fr.creatmon.shop.pass.PassConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.LinkedHashMap;
import java.util.Map;

public class StatsScreen extends Screen {

    private static final int W = 380, H = 226;
    private static final int HEADER = 28;

    private static final int BG = 0xFF0E1626, PANEL = 0xFF152235, DARK = 0xFF0A1520, CELL = 0xFF152235;
    private static final int GOLD = 0xFFD49E2A, GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFF8899AA;
    private static final int POK = 0xFF4FA3FF, CRE = 0xFFE0A030;
    private static final int LEG = 0xFFAA55FF;

    private final StatsSyncPacket data;
    private final Map<String, PassSyncPacket.TrackState> tracks = new LinkedHashMap<>();

    public StatsScreen(StatsSyncPacket data) {
        super(Component.literal("Statistiques"));
        this.data = data;
        for (var t : data.tracks()) tracks.put(t.id(), t);
    }

    private int ox() { return (width - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    protected void init() {
        super.init();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        g.fill(x, y, x + W, y + H, BG);
        border(g, x, y, W, H, GOLD);

        // Header
        g.fill(x, y, x + W, y + HEADER, DARK);
        g.fill(x, y + HEADER - 1, x + W, y + HEADER, GOLD_DIM);
        g.drawString(font, "STATISTIQUES", x + 10, y + 9, GOLD, false);

        // Close
        int cx = x + W - 20, cy = y + 6;
        boolean hClose = inside(mx, my, cx, cy, 14, 14);
        g.fill(cx, cy, cx + 14, cy + 14, hClose ? 0xFF3A1A1A : PANEL);
        border(g, cx, cy, 14, 14, hClose ? 0xFFFF5555 : GOLD_DIM);
        centered(g, "✕", cx + 7, cy + 3, hClose ? 0xFFFF5555 : WHITE);

        int pad = 6, cellH = 30;
        int row1y = y + HEADER + pad;
        int row2y = row1y + cellH + pad;
        int row3y = row2y + cellH + pad;
        int row4y = row3y + 37 + pad;

        // ── Ligne 1 : 4 cellules ───────────────────────────────────────
        int cw = (W - 5 * pad) / 4;
        cell(g, x + pad,              row1y, cw, cellH, "SOLDE",         balance(),      0xFFFFD700);
        cell(g, x + pad*2 + cw,       row1y, cw, cellH, "TEMPS DE JEU",  playtime(),     WHITE);
        cell(g, x + pad*3 + cw*2,     row1y, cw, cellH, "MORTS",         str(data.deaths()),    0xFFFF6666);
        cell(g, x + pad*4 + cw*3,     row1y, cw, cellH, "KILLS MOBS",    str(data.mobKills()),  0xFF44DD88);

        // ── Ligne 2 : 2 cellules ──────────────────────────────────────
        int cw2 = (W - 3 * pad) / 2;
        cell(g, x + pad,         row2y, cw2, cellH, "KILLS JOUEURS", str(data.playerKills()), 0xFFFF8844);
        cell(g, x + pad*2 + cw2, row2y, cw2, cellH, "DISTANCE",      distance(),              0xFF88CCFF);

        // ── Niveaux pass ──────────────────────────────────────────────
        level(g, x + pad, row3y, W - 2 * pad, "NIVEAU POKÉMON", tracks.get(PassConfig.COBBLEMON), POK);
        level(g, x + pad, row4y, W - 2 * pad, "NIVEAU CREATE",  tracks.get(PassConfig.CREATE),    CRE);

        // ── Légendaires ───────────────────────────────────────────────
        int row5y = row4y + 37 + pad;
        int cw5 = (W - 3 * pad) / 2;
        cell(g, x + pad,         row5y, cw5, cellH, "PROCHAIN SPAWN",    nextSpawnStr(),       LEG);
        cell(g, x + pad*2 + cw5, row5y, cw5, cellH, "STATUT LÉGENDAIRE", data.legStatus(), legStatusColor());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0 && inside(mx, my, ox() + W - 20, oy() + 6, 14, 14)) { onClose(); return true; }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { onClose(); return true; }
        if (minecraft.options.keyInventory.matches(keyCode, scanCode)) return true;
        return super.keyPressed(keyCode, scanCode, mods);
    }

    // ── Drawing helpers ───────────────────────────────────────────────

    private void cell(GuiGraphics g, int cx, int cy, int w, int h, String label, String value, int color) {
        g.fill(cx, cy, cx + w, cy + h, CELL);
        border(g, cx, cy, w, h, 0xFF1A2D42);
        small(g, label, cx + 4, cy + 3, GRAY);
        g.drawString(font, value, cx + 4, cy + 14, color, false);
    }

    private void level(GuiGraphics g, int cx, int cy, int w, String label, PassSyncPacket.TrackState t, int ac) {
        int h = 35;
        g.fill(cx, cy, cx + w, cy + h, CELL);
        border(g, cx, cy, w, h, 0xFF1A2D42);
        g.fill(cx, cy, cx + 2, cy + h, ac);
        small(g, label, cx + 6, cy + 3, GRAY);
        if (t == null) { g.drawString(font, "—", cx + 6, cy + 13, GRAY, false); return; }
        g.drawString(font, "Niv. " + t.level(), cx + 6, cy + 13, ac, false);
        String rank = t.name();
        g.drawString(font, rank, cx + w - 6 - font.width(rank), cy + 13, GRAY, false);
        boolean maxed = t.level() >= t.maxLevel();
        float frac = maxed ? 1f : t.xpInLevel() / (float) Math.max(1, t.xpForNext());
        int bx = cx + 6, by = cy + 25, bw = w - 12;
        g.fill(bx, by, bx + bw, by + 5, DARK);
        g.fill(bx, by, bx + (int) (bw * frac), by + 5, ac);
        String xp = maxed ? "MAX" : t.xpInLevel() + " / " + t.xpForNext() + " XP";
        small(g, xp, bx + bw - (int) (font.width(xp) * 0.75f), cy + 3, GRAY);
    }

    private void small(GuiGraphics g, String s, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1f);
        g.drawString(font, s, 0, 0, color, false);
        g.pose().popPose();
    }

    private void centered(GuiGraphics g, String s, int cx, int y, int color) {
        g.drawString(font, s, cx - font.width(s) / 2, y, color, false);
    }

    // ── Formatters ────────────────────────────────────────────────────

    private String balance() {
        String s = Integer.toString(data.balance());
        var sb = new StringBuilder();
        int off = s.length() % 3;
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (i - off) % 3 == 0) sb.append(' ');
            sb.append(s.charAt(i));
        }
        return sb + " €";
    }

    private String playtime() {
        long h = data.playSeconds() / 3600, m = (data.playSeconds() % 3600) / 60;
        return h + "h " + String.format("%02d", m) + "m";
    }

    private String distance() {
        long m = data.walkMeters();
        if (m >= 1000) return String.format("%.1f km", m / 1000.0);
        return m + " m";
    }

    private static String str(int n) { return Integer.toString(n); }

    private String nextSpawnStr() {
        long ms = data.nextSpawnEpochMs() - System.currentTimeMillis();
        if (ms <= 0) return "imminent";
        long min = ms / 60_000L;
        if (min < 60) return "dans " + min + " min";
        long h = min / 60, m = min % 60;
        return "dans " + h + "h" + String.format("%02d", m);
    }

    private int legStatusColor() {
        return switch (data.legStatus()) {
            case "éligible"     -> 0xFF44FF88;
            case "AFK"          -> 0xFFFF5555;
            case "désactivé", "hors dimension" -> GRAY;
            default             -> 0xFFFFAA00; // cooldown
        };
    }

    // ── Geometry ──────────────────────────────────────────────────────

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean isPauseScreen() { return false; }
}
