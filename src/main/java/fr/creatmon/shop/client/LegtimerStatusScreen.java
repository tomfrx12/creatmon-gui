package fr.creatmon.shop.client;

import fr.creatmon.shop.network.LegtimerStatusPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class LegtimerStatusScreen extends Screen {

    // ── Dimensions ────────────────────────────────────────────────────
    private static final int W       = 360;
    private static final int HEADER  = 28;
    private static final int PAD     = 6;
    private static final int INFO_H  = 54;  // bloc config
    private static final int ROW_H   = 18;  // hauteur par joueur
    private static final int LIST_MIN = 36; // hauteur min de la liste (2 lignes)
    private static final int BTN_W   = 90, BTN_H = 20;

    // ── Palette ───────────────────────────────────────────────────────
    private static final int BG      = 0xFF0E1626;
    private static final int DARK    = 0xFF0A1520;
    private static final int CELL    = 0xFF152235;
    private static final int GOLD    = 0xFFD49E2A;
    private static final int GOLD_D  = 0xFF7A5A18;
    private static final int WHITE   = 0xFFFFFFFF;
    private static final int GRAY    = 0xFF8899AA;
    private static final int GREEN   = 0xFF44FF88;
    private static final int ORANGE  = 0xFFFFAA00;
    private static final int RED     = 0xFFFF5555;
    private static final int LEG     = 0xFFAA55FF;

    private final LegtimerStatusPacket data;
    private final int h;

    public LegtimerStatusScreen(LegtimerStatusPacket data) {
        super(Component.literal("Légendaires"));
        this.data = data;
        int listH = Math.max(LIST_MIN, data.players().size() * ROW_H + (data.players().isEmpty() ? ROW_H : 0));
        this.h = HEADER + PAD + INFO_H + PAD + 14 + listH + PAD + BTN_H + PAD;
    }

    private int ox() { return (width - W) / 2; }
    private int oy() { return (height - h) / 2; }

    @Override
    protected void init() {
        super.init();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    // ── Render ────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        // Fond + bordure
        g.fill(x, y, x + W, y + h, BG);
        border(g, x, y, W, h, GOLD);
        g.fill(x, y + HEADER - 1, x + W, y + HEADER, GOLD_D);

        drawHeader(g, x, y, mx, my);

        int cy = y + HEADER + PAD;
        drawConfig(g, x, cy);

        cy += INFO_H + PAD;
        drawSectionLabel(g, x, cy, "JOUEURS DANS LA DIMENSION");

        cy += 14;
        drawPlayers(g, x, cy);

        cy += Math.max(LIST_MIN, data.players().size() * ROW_H + (data.players().isEmpty() ? ROW_H : 0)) + PAD;
        drawButtons(g, x, cy, mx, my);
    }

    private void drawHeader(GuiGraphics g, int x, int y, int mx, int my) {
        g.fill(x, y, x + W, y + HEADER, DARK);
        g.drawString(font, "LÉGENDAIRES", x + 10, y + 9, LEG, false);

        String status = data.enabled() ? "§aACTIF" : "§cDÉSACTIVÉ";
        int sw = font.width("ACTIF") + 20;
        int sx = x + W - 20 - sw;
        g.fill(sx, y + 7, sx + sw, y + 21, CELL);
        border(g, sx, y + 7, sw, 14, data.enabled() ? 0xFF224422 : 0xFF442222);
        g.drawString(font, status, sx + 6, y + 10, WHITE, false);

        // Fermer
        int cx = x + W - 18, cy2 = y + 7;
        boolean hov = inside(mx, my, cx, cy2, 12, 14);
        g.fill(cx, cy2, cx + 12, cy2 + 14, hov ? 0xFF3A1A1A : CELL);
        border(g, cx, cy2, 12, 14, hov ? RED : GOLD_D);
        centered(g, "✕", cx + 6, cy2 + 3, hov ? RED : WHITE);
    }

    private void drawConfig(GuiGraphics g, int x, int cy) {
        g.fill(x + PAD, cy, x + W - PAD, cy + INFO_H, CELL);
        border(g, x + PAD, cy, W - 2 * PAD, INFO_H, 0xFF1A2D42);
        g.fill(x + PAD, cy, x + PAD + 2, cy + INFO_H, LEG);

        int lx = x + PAD + 8, ly = cy + 5;
        small(g, "DIMENSION RESSOURCE", lx, ly, GRAY);
        g.drawString(font, data.resourceDimension(), lx, ly + 10, WHITE, false);

        ly += 24;
        String nextStr = nextSpawnStr();
        small(g, "PROCHAIN SPAWN", lx, ly, GRAY);
        g.drawString(font, nextStr, lx, ly + 10, LEG, false);

        int col2x = x + W / 2;
        small(g, "CHANCE", col2x, ly, GRAY);
        g.drawString(font, data.spawnChancePercent() + "%", col2x, ly + 10, WHITE, false);

        int col3x = col2x + 80;
        String cap = data.maxSpawnsPerHour() == 0 ? "illimité" : data.spawnsThisHour() + "/" + data.maxSpawnsPerHour();
        small(g, "SPAWNS/HEURE", col3x, ly, GRAY);
        g.drawString(font, cap, col3x, ly + 10, WHITE, false);
    }

    private void drawSectionLabel(GuiGraphics g, int x, int cy, String label) {
        g.fill(x + PAD, cy, x + W - PAD, cy + 1, GOLD_D);
        small(g, label, x + PAD + 2, cy + 3, GRAY);
    }

    private void drawPlayers(GuiGraphics g, int x, int cy) {
        List<LegtimerStatusPacket.PlayerStatus> players = data.players();
        if (players.isEmpty()) {
            g.drawString(font, "Aucun joueur dans la dimension ressource", x + PAD + 8, cy + 6, GRAY, false);
            return;
        }
        for (int i = 0; i < players.size(); i++) {
            var ps = players.get(i);
            int ry = cy + i * ROW_H;
            if (i % 2 == 0) g.fill(x + PAD, ry, x + W - PAD, ry + ROW_H, 0xFF0D1B2A);
            g.drawString(font, ps.name(), x + PAD + 8, ry + 5, WHITE, false);
            int sc = statusColor(ps.status());
            int sw = font.width(ps.status());
            g.drawString(font, ps.status(), x + W - PAD - 8 - sw, ry + 5, sc, false);
        }
    }

    private void drawButtons(GuiGraphics g, int x, int cy, int mx, int my) {
        // [RELOAD]
        int bx = x + PAD;
        boolean hR = inside(mx, my, bx, cy, BTN_W, BTN_H);
        g.fill(bx, cy, bx + BTN_W, cy + BTN_H, hR ? 0xFF1A3322 : CELL);
        border(g, bx, cy, BTN_W, BTN_H, hR ? GREEN : GOLD_D);
        centered(g, "RELOAD", bx + BTN_W / 2, cy + 6, hR ? GREEN : WHITE);

        // [FORCE]
        int bx2 = bx + BTN_W + PAD;
        boolean hF = inside(mx, my, bx2, cy, BTN_W, BTN_H);
        g.fill(bx2, cy, bx2 + BTN_W, cy + BTN_H, hF ? 0xFF332200 : CELL);
        border(g, bx2, cy, BTN_W, BTN_H, hF ? ORANGE : GOLD_D);
        centered(g, "FORCE", bx2 + BTN_W / 2, cy + 6, hF ? ORANGE : WHITE);
    }

    // ── Input ─────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();

        // Fermer
        if (inside(mx, my, x + W - 18, y + 7, 12, 14)) { onClose(); return true; }

        // Boutons
        int listH = Math.max(LIST_MIN, data.players().size() * ROW_H + (data.players().isEmpty() ? ROW_H : 0));
        int btnY  = y + HEADER + PAD + INFO_H + PAD + 14 + listH + PAD;

        if (inside(mx, my, x + PAD, btnY, BTN_W, BTN_H)) {
            click();
            onClose();
            minecraft.player.connection.sendCommand("admin legtimer reload");
            return true;
        }
        if (inside(mx, my, x + PAD + BTN_W + PAD, btnY, BTN_W, BTN_H)) {
            click();
            onClose();
            minecraft.player.connection.sendCommand("admin legtimer force");
            return true;
        }

        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { onClose(); return true; }
        if (minecraft.options.keyInventory.matches(keyCode, scanCode)) return true;
        return super.keyPressed(keyCode, scanCode, mods);
    }

    // ── Helpers ───────────────────────────────────────────────────────

    private String nextSpawnStr() {
        long ms = data.nextSpawnEpochMs() - System.currentTimeMillis();
        if (ms <= 0) return "imminent";
        long min = ms / 60_000L;
        if (min < 60) return "dans " + min + " min";
        long hh = min / 60, mm = min % 60;
        return "dans " + hh + "h" + String.format("%02d", mm);
    }

    private int statusColor(String status) {
        if (status.equals("éligible"))   return GREEN;
        if (status.equals("AFK"))        return RED;
        if (status.startsWith("cooldown")) return ORANGE;
        return GRAY;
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

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override public boolean isPauseScreen() { return false; }
}
