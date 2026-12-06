package fr.creatmon.shop.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class GuidePopupScreen extends Screen {

    private static final int BG       = 0xFF0E1626;
    private static final int DARK     = 0xDD0A1520;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;
    private static final int CMD_BG   = 0xFF152235;
    private static final int CMD_FG   = 0xFF5BCCFF;

    private static final int W = 290, H = 158;
    private static final int BTN_W = 110, BTN_H = 22;

    private boolean checked = false;

    // positions calculées au render, utilisées dans mouseClicked
    private int cbX, cbY;
    private int btnX, btnY;

    public GuidePopupScreen() {
        super(Component.empty());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);

        int x = (width  - W) / 2;
        int y = (height - H) / 2;

        // Fond + header sombre
        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + 24, DARK);
        border(g, x, y, W, H, GOLD);

        // Accents de coins
        int d = 3;
        g.fill(x + 2,     y + 2,     x + 2 + d, y + 2 + d, GOLD);
        g.fill(x+W-2-d,   y + 2,     x + W - 2, y + 2 + d, GOLD);
        g.fill(x + 2,     y+H-2-d,   x + 2 + d, y + H - 2, GOLD);
        g.fill(x+W-2-d,   y+H-2-d,   x + W - 2, y + H - 2, GOLD);

        // Titre
        String title = "GUIDE DU SERVEUR";
        g.drawString(font, title, x + W/2 - font.width(title)/2, y + 8, GOLD, false);
        g.fill(x, y + 24, x + W, y + 25, GOLD_DIM);

        // Texte d'explication
        String line1 = "Retrouve toutes les infos du serveur";
        String line2 = "dans le guide disponible en jeu.";
        g.drawString(font, line1, x + W/2 - font.width(line1)/2, y + 33, WHITE, false);
        g.drawString(font, line2, x + W/2 - font.width(line2)/2, y + 44, WHITE, false);

        // Label commande
        String label = "Obtiens-le avec la commande :";
        g.drawString(font, label, x + W/2 - font.width(label)/2, y + 61, GRAY, false);

        // Bloc commande
        String cmd = "/guide";
        int cmdW  = font.width(cmd) + 20;
        int cmdH  = 16;
        int cmdX  = x + W/2 - cmdW/2;
        int cmdY  = y + 73;
        g.fill(cmdX, cmdY, cmdX + cmdW, cmdY + cmdH, CMD_BG);
        border(g, cmdX, cmdY, cmdW, cmdH, GOLD);
        g.drawString(font, cmd, cmdX + cmdW/2 - font.width(cmd)/2, cmdY + (cmdH - 8)/2, CMD_FG, false);

        // Séparateur
        g.fill(x + 10, y + H - 44, x + W - 10, y + H - 43, GOLD_DIM);

        // Case à cocher
        int cbS = 10;
        cbX = x + 15;
        cbY = y + H - 35;
        g.fill(cbX, cbY, cbX + cbS, cbY + cbS, CMD_BG);
        border(g, cbX, cbY, cbS, cbS, checked ? GOLD : GOLD_DIM);
        if (checked) {
            g.fill(cbX + 2, cbY + 2, cbX + cbS - 2, cbY + cbS - 2, GOLD);
        }
        g.drawString(font, "Ne plus afficher", cbX + cbS + 5, cbY + 1, GRAY, false);

        // Bouton
        btnX = x + W - 15 - BTN_W;
        btnY = y + H - 38;
        boolean hov = inside(mx, my, btnX, btnY, BTN_W, BTN_H);
        g.fill(btnX, btnY, btnX + BTN_W, btnY + BTN_H, hov ? 0xFF22324A : CMD_BG);
        border(g, btnX, btnY, BTN_W, BTN_H, hov ? GOLD : GOLD_DIM);
        String btnLabel = "Compris !";
        g.drawString(font, btnLabel,
            btnX + BTN_W/2 - font.width(btnLabel)/2,
            btnY + (BTN_H - 8)/2,
            WHITE, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);

        if (inside(mx, my, cbX, cbY, 10, 10)) {
            checked = !checked;
            return true;
        }

        if (inside(mx, my, btnX, btnY, BTN_W, BTN_H)) {
            if (checked) PopupPrefs.setDismissed(true);
            onClose();
            return true;
        }

        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean shouldCloseOnEsc() { return true; }

    @Override
    public void onClose() { minecraft.setScreen(null); }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x,     y,     x + w, y + 1,   c);
        g.fill(x,     y+h-1, x + w, y + h,   c);
        g.fill(x,     y,     x + 1, y + h,   c);
        g.fill(x+w-1, y,     x + w, y + h,   c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
