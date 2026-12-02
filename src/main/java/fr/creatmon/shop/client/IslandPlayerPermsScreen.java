package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandPermsDataPacket.PermEntry;
import fr.creatmon.shop.network.IslandPlayerPermsPacket;
import fr.creatmon.shop.network.IslandPlayerPermsTogglePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class IslandPlayerPermsScreen extends Screen {

    private static final int W          = 310;
    private static final int HEADER_H   = 54;   // face + name
    private static final int ROW_H      = 28;
    private static final int FOOTER_H   = 16;
    private static final int FACE_SZ    = 32;
    private static final int TOGGLE_W   = 76;
    private static final int TOGGLE_H   = 20;

    private static final int BG        = 0xFF0E1626;
    private static final int DARK      = 0xFF0A1520;
    private static final int GOLD      = 0xFFD49E2A;
    private static final int GOLD_DIM  = 0xFF7A5A18;
    private static final int WHITE     = 0xFFFFFFFF;
    private static final int GRAY      = 0xFF8899AA;
    private static final int ON_BG     = 0xFF0F2918;
    private static final int OFF_BG    = 0xFF291212;
    private static final int ON_HOV    = 0xFF174022;
    private static final int OFF_HOV   = 0xFF3D1818;
    private static final int ON_BORDER = 0xFF44DD88;
    private static final int OFF_BORDER= 0xFFCC4444;

    private final String playerName;
    private final List<String> allPlayers;
    private final List<PermEntry> entries;
    private final boolean[] states;
    private final int H;

    public IslandPlayerPermsScreen(IslandPlayerPermsPacket pkt) {
        super(Component.literal("Permissions joueur"));
        this.playerName = pkt.playerName();
        this.allPlayers = pkt.allPlayers();
        this.entries    = pkt.perms();
        this.states     = new boolean[entries.size()];
        for (int i = 0; i < entries.size(); i++) states[i] = entries.get(i).visitorHas();
        this.H = HEADER_H + entries.size() * ROW_H + FOOTER_H;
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

        // Back button
        boolean backHov = inside(mx, my, x + 8, y + 8, 20, 18);
        g.fill(x + 8, y + 8, x + 28, y + 26, backHov ? 0xFF1E3450 : 0xFF152235);
        border(g, x + 8, y + 8, 20, 18, backHov ? GOLD : GOLD_DIM);
        g.drawString(font, "‹", x + 8 + (20 - font.width("‹")) / 2, y + 12, backHov ? GOLD : GRAY, false);

        // Player face (centered)
        int faceX = x + (W - FACE_SZ) / 2;
        int faceY = y + 10;
        renderFace(g, playerName, faceX, faceY);

        // Player name below face
        g.drawString(font, Component.literal(playerName).withStyle(s -> s.withBold(true)),
            x + (W - font.width(playerName)) / 2, faceY + FACE_SZ + 4, GOLD, false);

        // Permission rows
        int startY = y + HEADER_H;
        for (int i = 0; i < entries.size(); i++) {
            renderRow(g, mx, my, x, startY + i * ROW_H, i);
        }

        border(g, x, y, W, H, GOLD);
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     GOLD);
        g.fill(x + W - 2 - d, y + 2,         x + W - 2, y + 2 + d,     GOLD);
        g.fill(x + 2,         y + H - 2 - d, x + 2 + d, y + H - 2,     GOLD);
        g.fill(x + W - 2 - d, y + H - 2 - d, x + W - 2, y + H - 2,     GOLD);
    }

    private void renderRow(GuiGraphics g, int mx, int my, int x, int by, int i) {
        if (i > 0) g.fill(x + 12, by, x + W - 12, by + 1, 0xFF131F2F);

        g.drawString(font, entries.get(i).name(), x + 14, by + (ROW_H - 8) / 2, WHITE, false);

        int tx = x + W - TOGGLE_W - 12;
        int ty = by + (ROW_H - TOGGLE_H) / 2;
        boolean hov = inside(mx, my, tx, ty, TOGGLE_W, TOGGLE_H);
        boolean on  = states[i];
        g.fill(tx, ty, tx + TOGGLE_W, ty + TOGGLE_H, on ? (hov ? ON_HOV : ON_BG) : (hov ? OFF_HOV : OFF_BG));
        border(g, tx, ty, TOGGLE_W, TOGGLE_H, on ? ON_BORDER : OFF_BORDER);
        String label = on ? "✓  AUTORISÉ" : "✗  INTERDIT";
        int   col   = on ? ON_BORDER : OFF_BORDER;
        g.drawString(font, label, tx + (TOGGLE_W - font.width(label)) / 2, ty + (TOGGLE_H - 8) / 2, col, false);
    }

    private void renderFace(GuiGraphics g, String name, int x, int y) {
        ResourceLocation skin = findSkin(name);
        g.blit(skin, x, y, FACE_SZ, FACE_SZ, 8.0f, 8.0f, 8, 8, 64, 64);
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

        // Back button
        if (inside(mx, my, x + 8, y + 8, 20, 18)) {
            click();
            goBack();
            return true;
        }

        // Permission toggles
        int startY = y + HEADER_H;
        for (int i = 0; i < entries.size(); i++) {
            int by = startY + i * ROW_H;
            int tx = x + W - TOGGLE_W - 12;
            int ty = by + (ROW_H - TOGGLE_H) / 2;
            if (!inside(mx, my, tx, ty, TOGGLE_W, TOGGLE_H)) continue;
            click();
            states[i] = !states[i];
            PacketDistributor.sendToServer(new IslandPlayerPermsTogglePacket(playerName, entries.get(i).id(), states[i]));
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { goBack(); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    private void goBack() {
        if (IslandPermsScreen.lastPacket != null)
            minecraft.setScreen(new IslandPermsScreen(IslandPermsScreen.lastPacket));
        else
            minecraft.setScreen(new IslandScreen());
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
