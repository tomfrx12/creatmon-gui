package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandPermsDataPacket;
import fr.creatmon.shop.network.IslandPlayerPermsRequestPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class IslandPermsScreen extends Screen {

    private static final int W        = 310;
    private static final int ROW_H    = 32;
    private static final int HEADER_H = 46;
    private static final int FOOTER_H = 14;
    private static final int MAX_VIS  = 7;
    private static final int FACE_SZ  = 20;
    private static final int H = HEADER_H + MAX_VIS * ROW_H + FOOTER_H;

    private static final int BG       = 0xFF0E1626;
    private static final int DARK     = 0xFF0A1520;
    private static final int BTN_BG   = 0xFF152235;
    private static final int BTN_HOV  = 0xFF1E3450;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;

    // Conservé pour permettre à IslandPlayerPermsScreen de reconstruire cet écran au retour
    static IslandPermsDataPacket lastPacket;

    private final List<String> players;
    private final List<IslandPermsDataPacket.PermEntry> permDefs;
    private int scroll = 0;

    public IslandPermsScreen(IslandPermsDataPacket pkt) {
        super(Component.literal("Permissions"));
        lastPacket    = pkt;
        this.players  = pkt.playerNames();
        this.permDefs = pkt.permDefs();
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);

        g.drawString(font, Component.literal("PERMISSIONS").withStyle(s -> s.withBold(true)),
            x + (W - font.width("PERMISSIONS")) / 2, y + 12, GOLD, false);
        String sub = "Cliquez sur un joueur pour modifier ses droits";
        g.drawString(font, sub, x + (W - font.width(sub)) / 2, y + 29, GRAY, false);

        int vis = Math.min(MAX_VIS, players.size());
        for (int i = 0; i < vis; i++) {
            int idx = scroll + i;
            if (idx >= players.size()) break;
            String name = players.get(idx);
            int by = y + HEADER_H + i * ROW_H;
            boolean hov = inside(mx, my, x, by, W, ROW_H);

            if (hov) g.fill(x, by, x + W, by + ROW_H, BTN_HOV);
            else if (i % 2 == 0) g.fill(x, by, x + W, by + ROW_H, BTN_BG);
            g.fill(x, by, x + 1, by + ROW_H, hov ? GOLD_DIM : 0xFF1A2B3A);

            renderFace(g, name, x + 10, by + (ROW_H - FACE_SZ) / 2);

            g.drawString(font, name, x + 36, by + (ROW_H - 8) / 2, hov ? WHITE : 0xFFCCDDEE, false);

            String arrow = "›";
            g.drawString(font, arrow, x + W - 14, by + (ROW_H - 8) / 2, hov ? GOLD : GRAY, false);
        }

        if (players.isEmpty()) {
            String msg = "Aucun joueur en ligne.";
            g.drawString(font, msg, x + (W - font.width(msg)) / 2, y + HEADER_H + (H - HEADER_H - FOOTER_H) / 2 - 4, GRAY, false);
        }

        // Scroll indicator
        if (players.size() > MAX_VIS) {
            int barH = H - HEADER_H - FOOTER_H;
            int thumbH = Math.max(16, barH * MAX_VIS / players.size());
            int thumbY = y + HEADER_H + (barH - thumbH) * scroll / (players.size() - MAX_VIS);
            g.fill(x + W - 3, y + HEADER_H, x + W - 2, y + HEADER_H + barH, 0xFF1A2B3A);
            g.fill(x + W - 3, thumbY, x + W - 2, thumbY + thumbH, GOLD_DIM);
        }

        border(g, x, y, W, H, GOLD);
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     GOLD);
        g.fill(x + W - 2 - d, y + 2,         x + W - 2, y + 2 + d,     GOLD);
        g.fill(x + 2,         y + H - 2 - d, x + 2 + d, y + H - 2,     GOLD);
        g.fill(x + W - 2 - d, y + H - 2 - d, x + W - 2, y + H - 2,     GOLD);
    }

    private void renderFace(GuiGraphics g, String name, int x, int y) {
        ResourceLocation skin = findSkin(name);
        // Face intérieure (UV 8,8 dans une texture 64×64)
        g.blit(skin, x, y, FACE_SZ, FACE_SZ, 8.0f, 8.0f, 8, 8, 64, 64);
        // Couche chapeau (UV 40,8), légèrement plus grande pour l'effet de superposition
        g.blit(skin, x - 1, y - 1, FACE_SZ + 2, FACE_SZ + 2, 40.0f, 8.0f, 8, 8, 64, 64);
    }

    private ResourceLocation findSkin(String name) {
        return minecraft.level.players().stream()
            .filter(p -> p.getName().getString().equalsIgnoreCase(name))
            .findFirst()
            .map(p -> ((AbstractClientPlayer) p).getSkin().texture())
            .orElseGet(() -> ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png"));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();
        int vis = Math.min(MAX_VIS, players.size());
        for (int i = 0; i < vis; i++) {
            int idx = scroll + i;
            if (idx >= players.size()) break;
            int by = y + HEADER_H + i * ROW_H;
            if (!inside(mx, my, x, by, W, ROW_H)) continue;
            click();
            PacketDistributor.sendToServer(new IslandPlayerPermsRequestPacket(players.get(idx)));
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, players.size() - MAX_VIS);
        scroll = (int) Math.max(0, Math.min(max, scroll - dy));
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

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);     g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);     g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean isPauseScreen() { return false; }
}
