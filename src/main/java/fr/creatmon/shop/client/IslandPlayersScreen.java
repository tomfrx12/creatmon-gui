package fr.creatmon.shop.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

public class IslandPlayersScreen extends Screen {

    private static final int W        = 310;
    private static final int ROW_H    = 26;
    private static final int HEADER_H = 46;
    private static final int FOOTER_H = 14;
    private static final int MAX_VIS  = 7;

    private static final int BG       = 0xFF0E1626;
    private static final int PANEL    = 0xFF152235;
    private static final int DARK     = 0xFF0A1520;
    private static final int ROW_ALT  = 0xFF0D1A28;
    private static final int ROW_HOV  = 0xFF1E3450;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;

    private final List<String> players;
    private int scroll = 0;

    public IslandPlayersScreen(List<String> players) {
        super(Component.literal("Permissions des joueurs"));
        this.players = players;
    }

    private int screenH() {
        return HEADER_H + Math.max(1, Math.min(players.size(), MAX_VIS)) * ROW_H + FOOTER_H;
    }
    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - screenH()) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy(), h = screenH();

        g.fill(x, y, x + W, y + h, BG);

        // Header
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        g.drawString(font,
            Component.literal("PERMISSIONS DES JOUEURS").withStyle(s -> s.withBold(true)),
            x + 10, y + 10, GOLD, false);
        String sub = players.size() + " joueur" + (players.size() > 1 ? "s" : "");
        g.drawString(font, sub, x + 10, y + 26, GRAY, false);

        // Close button
        int cx = x + W - 20, cy = y + 7;
        boolean hClose = inside(mx, my, cx, cy, 14, 14);
        g.fill(cx, cy, cx + 14, cy + 14, hClose ? 0xFF3A1A1A : PANEL);
        border(g, cx, cy, 14, 14, hClose ? 0xFFFF5555 : GOLD_DIM);
        centered(g, "✕", cx + 7, cy + 3, hClose ? 0xFFFF5555 : WHITE);

        // Player rows
        if (players.isEmpty()) {
            String msg = "Aucun joueur en ligne.";
            g.drawString(font, msg, x + (W - font.width(msg)) / 2, y + HEADER_H + 10, GRAY, false);
        } else {
            int visible = Math.min(players.size() - scroll, MAX_VIS);
            for (int i = 0; i < visible; i++) {
                String name = players.get(scroll + i);
                int ry = y + HEADER_H + i * ROW_H;
                boolean hov = inside(mx, my, x, ry, W, ROW_H);
                g.fill(x + 1, ry, x + W - 1, ry + ROW_H - 1,
                    hov ? ROW_HOV : (i % 2 == 0 ? ROW_ALT : PANEL));
                g.drawString(font, name, x + 12, ry + (ROW_H - 8) / 2, WHITE, false);
                // Arrow indicator
                g.drawString(font, "›", x + W - 18, ry + (ROW_H - 8) / 2, GOLD_DIM, false);
            }
        }

        // Footer scroll indicator
        if (players.size() > MAX_VIS) {
            int end = scroll + Math.min(players.size() - scroll, MAX_VIS);
            String page = (scroll + 1) + "–" + end + " / " + players.size();
            small(g, page, x + W - 8 - (int)(font.width(page) * 0.75f), y + h - 11, GRAY);
        }

        border(g, x, y, W, h, GOLD);
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     GOLD);
        g.fill(x + W - 2 - d, y + 2,         x + W - 2, y + 2 + d,     GOLD);
        g.fill(x + 2,         y + h - 2 - d, x + 2 + d, y + h - 2,     GOLD);
        g.fill(x + W - 2 - d, y + h - 2 - d, x + W - 2, y + h - 2,     GOLD);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy(), h = screenH();

        if (inside(mx, my, x + W - 20, y + 7, 14, 14)) { onClose(); return true; }

        if (!players.isEmpty()) {
            int visible = Math.min(players.size() - scroll, MAX_VIS);
            for (int i = 0; i < visible; i++) {
                int ry = y + HEADER_H + i * ROW_H;
                if (inside(mx, my, x, ry, W, ROW_H)) {
                    click();
                    minecraft.setScreen(new IslandPlayerDetailScreen(players, players.get(scroll + i)));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, players.size() - MAX_VIS);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { minecraft.setScreen(new IslandScreen()); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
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

    @Override public boolean isPauseScreen() { return false; }
}
