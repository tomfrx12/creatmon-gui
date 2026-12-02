package fr.creatmon.shop.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public class IslandPlayerDetailScreen extends Screen {

    private static final int W      = 310;
    private static final int BTN_W  = 254;
    private static final int BTN_H  = 38;
    private static final int BTN_GAP = 10;
    private static final int BTN_X  = (W - BTN_W) / 2;
    private static final int SKIN_SIZE = 64; // render box width/height
    private static final int HEADER_H = 46;
    private static final int H = HEADER_H + 14 + SKIN_SIZE + 14 + 2 * BTN_H + BTN_GAP + 16;

    private static final int BG       = 0xFF0E1626;
    private static final int PANEL    = 0xFF152235;
    private static final int DARK     = 0xFF0A1520;
    private static final int BTN_BG   = 0xFF152235;
    private static final int BTN_HOV  = 0xFF1E3450;
    private static final int LOCKED   = 0xFF2A3445;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;
    private static final int PURPLE   = 0xFFBB88FF;

    private final List<String> allPlayers;
    private final String playerName;

    // Tooltip à afficher après le rendu principal
    private boolean showPlaceholderTooltip = false;
    private int tooltipX, tooltipY;

    public IslandPlayerDetailScreen(List<String> allPlayers, String playerName) {
        super(Component.literal(playerName));
        this.allPlayers = allPlayers;
        this.playerName = playerName;
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();
        showPlaceholderTooltip = false;

        g.fill(x, y, x + W, y + H, BG);

        // Header
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        g.drawString(font,
            Component.literal(playerName.toUpperCase()).withStyle(s -> s.withBold(true)),
            x + (W - font.width(playerName.toUpperCase())) / 2, y + 10, GOLD, false);
        String sub = "Modifier les droits d'accès";
        g.drawString(font, sub, x + (W - font.width(sub)) / 2, y + 28, GRAY, false);

        // Back button
        int bkx = x + 8, bky = y + 10;
        boolean hBack = inside(mx, my, bkx, bky, 20, 14);
        g.fill(bkx, bky, bkx + 20, bky + 14, hBack ? 0xFF1E3450 : PANEL);
        border(g, bkx, bky, 20, 14, hBack ? GOLD : GOLD_DIM);
        g.drawString(font, "‹", bkx + 6, bky + 3, hBack ? GOLD : WHITE, false);

        // Skin / avatar
        int skinY = y + HEADER_H + 14;
        int skinCX = x + W / 2;
        Player target = findPlayer();
        if (target != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, skinCX - SKIN_SIZE / 2, skinY, skinCX + SKIN_SIZE / 2, skinY + SKIN_SIZE,
                25, 0f, mx, my, target);
        } else {
            // Cadre gris si le joueur est hors-ligne
            g.fill(skinCX - 24, skinY + 8, skinCX + 24, skinY + SKIN_SIZE - 8, PANEL);
            border(g, skinCX - 24, skinY + 8, 48, SKIN_SIZE - 16, GOLD_DIM);
            g.drawString(font, "?", skinCX - 3, skinY + 24, GRAY, false);
            small(g, "hors-ligne", skinCX - 20, skinY + SKIN_SIZE - 6, GRAY);
        }

        // Boutons
        int startY = skinY + SKIN_SIZE + 14;
        renderBtn(g, mx, my, x + BTN_X, startY,           BTN_W, BTN_H, "MODIFIER LES DROITS",  WHITE,  true,  true);
        renderBtn(g, mx, my, x + BTN_X, startY + BTN_H + BTN_GAP, BTN_W, BTN_H, "RÔLE : CRÉATEUR", PURPLE, false, true);

        // Bordure
        border(g, x, y, W, H, GOLD);
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     GOLD);
        g.fill(x + W - 2 - d, y + 2,         x + W - 2, y + 2 + d,     GOLD);
        g.fill(x + 2,         y + H - 2 - d, x + 2 + d, y + H - 2,     GOLD);
        g.fill(x + W - 2 - d, y + H - 2 - d, x + W - 2, y + H - 2,     GOLD);

        if (showPlaceholderTooltip)
            g.renderTooltip(font,
                Component.literal("Bientôt disponible !").withStyle(s -> s.withColor(0x8899AA)),
                tooltipX, tooltipY);
    }

    private void renderBtn(GuiGraphics g, int mx, int my,
                           int bx, int by, int bw, int bh,
                           String label, int color, boolean wip, boolean enabled) {
        boolean hov = enabled && inside(mx, my, bx, by, bw, bh);
        g.fill(bx, by, bx + bw, by + bh, hov ? BTN_HOV : BTN_BG);
        border(g, bx, by, bw, bh, hov ? GOLD : GOLD_DIM);
        g.fill(bx, by, bx + 2, by + bh, color);
        int textColor = hov ? color : WHITE;
        g.drawString(font, label, bx + (bw - font.width(label)) / 2, by + (bh - 8) / 2, textColor, false);
        if (wip && hov) {
            showPlaceholderTooltip = true;
            tooltipX = mx; tooltipY = my;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();

        // Retour
        if (inside(mx, my, x + 8, y + 10, 20, 14)) {
            click();
            minecraft.setScreen(new IslandPlayersScreen(allPlayers));
            return true;
        }

        // Les 2 boutons sont WIP → juste le son, le tooltip s'affiche déjà au survol
        int startY = y + HEADER_H + 14 + SKIN_SIZE + 14;
        if (inside(mx, my, x + BTN_X, startY, BTN_W, BTN_H)
         || inside(mx, my, x + BTN_X, startY + BTN_H + BTN_GAP, BTN_W, BTN_H)) {
            click();
            return true;
        }

        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { minecraft.setScreen(new IslandPlayersScreen(allPlayers)); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    private Player findPlayer() {
        if (minecraft.level == null) return null;
        return minecraft.level.players().stream()
            .filter(p -> p.getName().getString().equalsIgnoreCase(playerName))
            .findFirst().orElse(null);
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

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean isPauseScreen() { return false; }
}
