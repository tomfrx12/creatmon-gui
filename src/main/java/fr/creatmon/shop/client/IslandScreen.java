package fr.creatmon.shop.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class IslandScreen extends Screen {

    private static final int W      = 310;
    private static final int BTN_W  = 274;
    private static final int BTN_H  = 40;
    private static final int BTN_GAP = 12;
    private static final int BTN_X  = (W - BTN_W) / 2;
    private static final int N_BTNS = 3;
    private static final int HEADER_H = 56;
    private static final int PAD_TOP  = 14;
    private static final int PAD_BOT  = 44;
    private static final int H = HEADER_H + PAD_TOP + N_BTNS * BTN_H + (N_BTNS - 1) * BTN_GAP + PAD_BOT;

    private static final int BG       = 0xFF0E1626;
    private static final int BTN_BG   = 0xFF152235;
    private static final int BTN_HOV  = 0xFF1E3450;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;
    private static final int DARK     = 0xFF0A1520;

    private static final int[]    COLORS = { 0xFF44FF88, 0xFF44DDFF, 0xFFFFDD44 };
    private static final String[] LABELS = { "ALLER SUR MON ÎLE", "AMÉLIORATIONS", "PERMISSIONS DES JOUEURS" };
    private static final String[] CMDS   = { "is go",             "is upgrade",   "is joueurs"              };

    public IslandScreen() {
        super(Component.literal("Menu de l'Île"));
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

        // Titre
        g.drawString(font,
            Component.literal("MENU DE L'ÎLE").withStyle(s -> s.withBold(true)),
            x + (W - font.width("MENU DE L'ÎLE")) / 2, y + 12, GOLD, false);

        // Underline sous le titre
        g.fill(x + BTN_X, y + 26, x + BTN_X + BTN_W, y + 27, GOLD_DIM);

        // Sous-titre
        String sub = "Gérez votre île et vos permissions";
        g.drawString(font, sub, x + (W - font.width(sub)) / 2, y + 36, GRAY, false);

        // Boutons
        int startY = y + HEADER_H + PAD_TOP;
        for (int i = 0; i < N_BTNS; i++) {
            int bx = x + BTN_X, by = startY + i * (BTN_H + BTN_GAP);
            boolean hov = inside(mx, my, bx, by, BTN_W, BTN_H);
            g.fill(bx, by, bx + BTN_W, by + BTN_H, hov ? BTN_HOV : BTN_BG);
            border(g, bx, by, BTN_W, BTN_H, hov ? GOLD : GOLD_DIM);
            g.fill(bx, by, bx + 2, by + BTN_H, COLORS[i]);
            int textColor = hov ? COLORS[i] : WHITE;
            g.drawString(font, LABELS[i], bx + (BTN_W - font.width(LABELS[i])) / 2, by + (BTN_H - 8) / 2, textColor, false);
        }

        // Bordure + coins
        border(g, x, y, W, H, GOLD);
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     GOLD);
        g.fill(x + W - 2 - d, y + 2,         x + W - 2, y + 2 + d,     GOLD);
        g.fill(x + 2,         y + H - 2 - d, x + 2 + d, y + H - 2,     GOLD);
        g.fill(x + W - 2 - d, y + H - 2 - d, x + W - 2, y + H - 2,     GOLD);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int startY = oy() + HEADER_H + PAD_TOP;
        for (int i = 0; i < N_BTNS; i++) {
            int bx = ox() + BTN_X, by = startY + i * (BTN_H + BTN_GAP);
            if (!inside(mx, my, bx, by, BTN_W, BTN_H)) continue;
            click();
            onClose();
            minecraft.player.connection.sendCommand(CMDS[i]);
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { onClose(); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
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
