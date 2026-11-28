package fr.creatmon.shop.client;

import fr.creatmon.shop.network.WarpTeleportPacket;
import fr.creatmon.shop.warp.WarpEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class WarpScreen extends Screen {

    private static final int W = 360, ROW_H = 22, HEADER = 28, FOOTER = 10;
    private static final int MAX_VISIBLE = 7;
    private static final int BTN_W = 90;

    private static final int BG = 0xFF0E1626, PANEL = 0xFF152235, DARK = 0xFF0A1520;
    private static final int GOLD = 0xFFD49E2A, GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFF8899AA;

    private final List<WarpEntry> warps;
    private int scrollOffset = 0;

    public WarpScreen(List<WarpEntry> warps) {
        super(Component.literal("Warps"));
        this.warps = warps;
    }

    private int screenH() { return HEADER + Math.max(1, Math.min(warps.size(), MAX_VISIBLE)) * ROW_H + FOOTER; }
    private int ox() { return (width - W) / 2; }
    private int oy() { return (height - screenH()) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy(), h = screenH();

        g.fill(x, y, x + W, y + h, BG);
        border(g, x, y, W, h, GOLD);

        // Header
        g.fill(x, y, x + W, y + HEADER, DARK);
        g.fill(x, y + HEADER - 1, x + W, y + HEADER, GOLD_DIM);
        g.drawString(font, "WARPS DES ÎLES", x + 10, y + 9, GOLD, false);

        // Close
        int cx = x + W - 20, cy = y + 6;
        boolean hClose = inside(mx, my, cx, cy, 14, 14);
        g.fill(cx, cy, cx + 14, cy + 14, hClose ? 0xFF3A1A1A : PANEL);
        border(g, cx, cy, 14, 14, hClose ? 0xFFFF5555 : GOLD_DIM);
        centered(g, "✕", cx + 7, cy + 3, hClose ? 0xFFFF5555 : WHITE);

        if (warps.isEmpty()) {
            g.drawCenteredString(font, "Aucun warp disponible.", x + W / 2, y + HEADER + 10, GRAY);
            return;
        }

        int visible = Math.min(warps.size() - scrollOffset, MAX_VISIBLE);
        for (int i = 0; i < visible; i++) {
            WarpEntry e = warps.get(scrollOffset + i);
            int ry = y + HEADER + i * ROW_H;
            g.fill(x + 1, ry, x + W - 1, ry + ROW_H - 1, (i % 2 == 0) ? 0xFF0D1A28 : PANEL);

            g.drawString(font, e.ownerName(), x + 8, ry + 7, WHITE, false);
            g.drawString(font, shortDim(e.dimension()), x + 130, ry + 7, GRAY, false);
            String coords = (int) e.x() + " " + (int) e.y() + " " + (int) e.z();
            g.drawString(font, coords, x + 200, ry + 7, GRAY, false);

            int bx = x + W - BTN_W - 4, by = ry + 2;
            boolean hBtn = inside(mx, my, bx, by, BTN_W, ROW_H - 4);
            g.fill(bx, by, bx + BTN_W, by + ROW_H - 4, hBtn ? 0xFF224433 : 0xFF1A2A3A);
            border(g, bx, by, BTN_W, ROW_H - 4, hBtn ? 0xFF44DD88 : GOLD_DIM);
            centered(g, "TÉLÉPORTER", bx + BTN_W / 2, by + 4, hBtn ? 0xFF44DD88 : WHITE);
        }

        if (warps.size() > MAX_VISIBLE) {
            int end = scrollOffset + visible;
            small(g, (scrollOffset + 1) + "-" + end + " / " + warps.size(), x + W - 55, y + h - 9, GRAY);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();
        if (inside(mx, my, x + W - 20, y + 6, 14, 14)) { onClose(); return true; }

        if (!warps.isEmpty()) {
            int visible = Math.min(warps.size() - scrollOffset, MAX_VISIBLE);
            for (int i = 0; i < visible; i++) {
                int ry = y + HEADER + i * ROW_H;
                int bx = x + W - BTN_W - 4, by = ry + 2;
                if (inside(mx, my, bx, by, BTN_W, ROW_H - 4)) {
                    click();
                    PacketDistributor.sendToServer(new WarpTeleportPacket(warps.get(scrollOffset + i).ownerUuid()));
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scrollOffset = Math.max(0, Math.min(Math.max(0, warps.size() - MAX_VISIBLE), scrollOffset - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { onClose(); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    private static String shortDim(String dim) {
        if (dim.contains("overworld")) return "Surface";
        if (dim.contains("nether"))    return "Nether";
        if (dim.contains("the_end"))   return "End";
        int c = dim.indexOf(':');
        return c >= 0 ? dim.substring(c + 1) : dim;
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
